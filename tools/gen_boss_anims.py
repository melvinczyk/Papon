#!/usr/bin/env python3
"""Generates the animations of the Taco Truck's back room and its boss fight.

Writes, under src/main/resources/assets/papon/animations/entity/:
  gerbin.animation.json       Gerbin the dishwasher (gen_gerbin.py rig)
  papon_boss.animation.json   Chef Papon as the boss (gen_vendor.py papon_boss, the wkcr rig)

Conventions are the rest of the mod's (gen_anims.py): rot X < 0 swings a limb forward and tilts a
torso back; arm_r Z > 0 / arm_l Z < 0 raise an arm outward; arm_r Y < 0 / arm_l Y > 0 swing it
inward. Props hide by scale 0 and are pinned to 0 in every animation that does not key them.
Papon's arms are stubs, so reaches stretch them (scale Y about the shoulder).

Lengths of one-shots are state durations in Java (GerbinState, BossState); keep them in step:
  gerbin: chop loops 6.0 s (GerbinState.CHOP runs 3 loops), wash loops 5.0 s (3 loops),
          look 3.0 s, shocked 2.0 s
  boss:   leap_out 1.5, chug 5.0, roar 2.0, swipe 1.4 (hits 0.5 / 1.0), swipe_overhead 1.3 (hit 1.0),
          leap (AI-held; launch 0.5, dive 1.45-1.55), leap_land 1.5, charge_windup 0.7, charge (loop),
          stagger 2.0, uppercut 1.1 (hit 0.6), air_spike (AI-held; spike 0.45), slam 2.5 (unused),
          breath 3.0 (fire 0.8-2.6), throw 2.0 (release 1.1), drink_handle 2.5, enter_car 0.8,
          exit_stumble 4.0, phase 3.0 (roar 1.2), death 5.0,
          dash_combo 2.75 (hits 0.65 / 1.15 / 1.65, spin 2.15), van_kick 1.2 (kick 0.55),
          grab_lunge (AI-held; lunge 0.45), grab_combo 4.5 (torch 0.8-2.2, salt 2.5-3.4, throw 3.95),
          p2_kneel 6.0, p2_talk 3.5, p2_season 5.0 (shaker 0.6-3.3, golden at 4.0), p2_scream 3.5 (scream 0.75), p2_arrive 2.5 (no coliseum), fly (loop),
          the coliseum: p2_arrive_sky 5.0 (lands 1.8, snap 3.7), p2_notice 3.0, p2_march (loop), p2_wake 3.5
          (clangs 0.85 / 1.6 / 2.1), p2_wait (loop), p2_kick 1.5 (kick 0.6), p2_count 5.6, p2_groove (loop, a bar),
          p2_apology 8.9 (aura from 5.5), p2_resume 3.0 (held), p2_hype 8.0 (ends on the first sung word),
          p2_solo 3.0,
          p2_barrage 2.0 (slam 1.85), p2_meteor 3.5, van_throw 2.6 (throw 1.8), p2_dive (loop),
          guard (AI-held, crossed cleavers), riposte 0.9 (shove 0.25, scissor 0.6), evade 0.5, cleaver_toss 1.5 (echoes 0.1 / 0.4 / 0.7), echo_throw 2.2 (throws 0.8 / 1.4),
          burrito_toss 1.8 (throw 1.0, lands 1.3), drunk_swig 0.7, drunk_flurry 3.0 (hits 0.5/0.85/1.2/1.55/1.9, hammer 2.5),
          haymaker 2.5 (glint 1.5, hit 1.8), comal_slam 2.0 (slam 0.9), brick 1.8 (pedal 1.0),
          qte_hold_cleaver / qte_hold_bottle / qte_hold_suplex (loops), qte_fail_* 2.0 (hit 1.2), qte_broken 4.0,
          p2_fry_volley 3.0 (fries 1.0-2.2), p2_mash_slam 2.5 (slams 0.8 / 1.6), p2_tot_throw 2.0 (throw 1.1),
          p2_stomp 1.8 (stomp 0.7, sprouts 1.4), p2_gravity 5.0 (falls 4.2)
          phase three: p3_knockback 2.5 (lands 0.7), p3_glare (beats glare.*), p3_glare_hold / p3_stalk (loops), p3_snatch (snatch.*: the grab); scene 4
          (boss/GodScene; beats quiet.*, gold.*, serenade.*, ascend.*, verdict.*, toss.*, car.*, crush.*, showcar.*, go.*): p3_return, p3_blackout, p3_serenade
          (serenade.end: the song's opening, the hands moved by client/BossModel), p3_verdict, p3_toss, p3_dance (beats)
          Ascended's moves: a_fly / a_duel_fly / a_shred (loops), a_combo 3.2, a_comet_land 1.5, a_laser 5.5,
          a_solar 8.5, a_conduct 8.0, a_duel_smash 2.5, a_duel_shame 4.0, a_pinata 7.0, a_braziers 5.5, a_nova 7.5, a_spent 4.0,
          qte_hold_crush (loop), qte_fail_crush 2.0
          phase four: p4_rise / p4_hammer / p4_strike / p4_reveal / p4_trueform (beats p4.*), p4_moonrays (loop);
          El Rey de los Muertos: d_fly / d_gigante / d_petalos / d_conduct / d_danza / d_luna (loops), d_martillo 3.2,
          d_grieta 10.0
  boss "form" controller (phase two only): p2_sprout 3.5 (with p2_scream), p2_form_idle, p2_form_fly,
          p2_form_attack (loops), p2_form_lift 1.0, p2_form_aura 4.0
"""
import cantina
import fight_acting as fa
import json
import math

import numpy as np
import os
import sys

from gen_anims import guard_brows, EPS
from gen_npc_anims import Pinned, osc

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
OUT_DIR = os.path.join(ROOT, 'src/main/resources/assets/papon/animations/entity')
SHOWN, HIDDEN = [1, 1, 1], [0, 0, 0]


def _load_beats():
    path = os.path.join(ROOT, 'src/main/resources/assets/papon/voice/boss2.json')
    try:
        return json.load(open(path))
    except (OSError, ValueError):
        return {}


BEATS_FILE = _load_beats()
VOICE_BEATS = BEATS_FILE.get('beats', {})


def beat(key, default):
    """A moment of the phase-two cutscene in SECONDS, timed to his voice (gen_boss_voice.beats, ticks in
    voice/boss2.json); `default` (ticks) without it. The Java reads the same numbers (VoiceLines.beat)."""
    return round(VOICE_BEATS.get(key, default) / 20.0, 2)


ARM_REACH = 6.5     # px from the shoulder pivot to the fist (gen_vendor HAND_R/L)


def stretch(a, arm, keys):
    """Papon's arms are stubs: a reach stretches one (scale Y about the shoulder). On the boss the
    stretch goes to the arm's cube (`arm_*_mesh`) and the fist (`hand_*`, which carries the props)
    slides down the arm to its new end, so nothing he holds is warped (gen_vendor.rig_hands)."""
    if isinstance(a, (B, F)) and arm in ('arm_r', 'arm_l'):
        a.scale(arm + '_mesh', [(t, [1, k, 1]) + tuple(rest) for t, k, *rest in keys], 'lin')
        a.pos('hand_' + arm[-1], [(t, [0, -(k - 1) * ARM_REACH, 0]) + tuple(rest) for t, k, *rest in keys], 'lin')
        return
    a.scale(arm, [(t, [1, k, 1]) + tuple(rest) for t, k, *rest in keys], 'lin')


# ===================================================================== Gerbin

class G(Pinned):
    pins = ['knife', 'tomato', 'brush', 'lettuce_held', 'chop_station', 'sink_station', 'pillow']


CHOP_UP = [-98, -14, 0]       # knife arm out over the board, tip lifted
CHOP_DN = [-87, -14, 0]       # ...rocked down onto the board
HOLD_L = [-80, 18, 0]         # left glove steadying the lettuce
WASH_R = [-70, -8, 0]         # both hands down in the sink
WASH_L = [-70, 8, 0]


def g_idle():
    a = G('idle', 4.0, True)
    a.pos('torso', [(0, [0, 0, 0]), (2.0, [0, 0.25, 0]), (4.0, [0, 0, 0])])
    a.rot('tail', [(0, [0, 0, 0]), (1.0, [8, 6, 0]), (2.0, [0, 0, 0]), (3.0, [8, -6, 0]), (4.0, [0, 0, 0])])
    a.rot('head', [(0, [0, 0, 0]), (1.2, [0, 0, 0]), (1.5, [0, 25, 0], 'easeInOutSine'), (2.2, [0, 25, 0]),
                   (2.5, [0, 0, 0], 'easeInOutSine'), (4.0, [0, 0, 0])], 'lin')
    a.rot('ear_r', [(0, [0, 0, 0]), (2.9, [0, 0, 0]), (3.0, [0, 0, -20]), (3.1, [0, 0, 0]), (4.0, [0, 0, 0])])
    a.rot('arm_r', [(0, [0, 0, 2]), (2.0, [-3, 0, 4]), (4.0, [0, 0, 2])])
    a.rot('arm_l', [(0, [0, 0, -2]), (2.0, [-3, 0, -4]), (4.0, [0, 0, -2])])
    return a


def g_walk():
    a = G('walk', 0.8, True)
    a.rot('leg_r', [(0, [28, 0, 0]), (0.4, [-28, 0, 0]), (0.8, [28, 0, 0])])
    a.rot('leg_l', [(0, [-28, 0, 0]), (0.4, [28, 0, 0]), (0.8, [-28, 0, 0])])
    a.rot('arm_r', [(0, [-24, 0, 4]), (0.4, [22, 0, 4]), (0.8, [-24, 0, 4])])
    a.rot('arm_l', [(0, [22, 0, -4]), (0.4, [-24, 0, -4]), (0.8, [22, 0, -4])])
    a.pos('root', [(0, [0, 0, 0]), (0.2, [0, 0.8, 0]), (0.4, [0, 0, 0]), (0.6, [0, 0.8, 0]), (0.8, [0, 0, 0])])
    a.rot('root', [(0, [0, 0, -3]), (0.4, [0, 0, 3]), (0.8, [0, 0, -3])])
    a.rot('tail', [(0, [10, 14, 0]), (0.4, [10, -14, 0]), (0.8, [10, 14, 0])])
    a.rot('apron_flap', [(0, [-6, 0, 0]), (0.2, [4, 0, 0]), (0.4, [-6, 0, 0]), (0.6, [4, 0, 0]), (0.8, [-6, 0, 0])])
    return a


def g_chop():
    """6.0 s loop. Grabs a head from the crate, rock-chops it to shreds, sweeps them into the bowl,
    wipes his brow."""
    a = G('chop', 6.0, True)
    a.scale('chop_station', [(0, SHOWN)], 'lin')
    a.scale('knife', [(0, SHOWN)], 'lin')
    # left arm: crate (front-left) -> onto the board -> steadies it -> wipes his brow
    a.rot('arm_l', [(0, HOLD_L), (0.3, [-100, -28, 0], 'easeInOutSine'), (0.45, [-104, -30, 0]),
                    (0.75, HOLD_L, 'easeInOutSine'), (4.0, HOLD_L), (4.3, [-20, 0, -6], 'easeInOutSine'),
                    (5.1, [-20, 0, -6]), (5.35, [-150, 40, 0], 'easeInOutSine'), (5.55, [-150, 14, 0]),
                    (5.75, [-150, 40, 0]), (6.0, HOLD_L, 'easeInOutSine')], 'lin')
    a.vis('lettuce_held', False, [(0.42, True), (0.75, False)])
    # right arm: rock-chop 16 times, then the sweep
    keys = [(0, CHOP_UP), (0.8, CHOP_UP)]
    t = 0.8
    for i in range(16):
        keys.append((round(t + 0.1, 2), CHOP_DN, 'easeInQuad'))
        keys.append((round(t + 0.2, 2), CHOP_UP, 'easeOutQuad'))
        t += 0.2
    keys += [(4.2, [-86, -40, 0], 'easeInOutSine'), (4.7, [-86, 24, 0], 'easeInOutSine'), (5.0, CHOP_UP, 'easeInOutSine'),
             (6.0, CHOP_UP)]
    a.rot('arm_r', keys, 'lin')
    a.rot('knife', [(0, [0, 0, 0]), (4.0, [0, 0, 0]), (4.2, [0, 0, 80], 'easeInOutSine'), (4.9, [0, 0, 80]),
                    (5.1, [0, 0, 0]), (6.0, [0, 0, 0])], 'lin')
    # the lettuce: appears on the board, shrinks under the knife, the shreds pile up and get swept off
    a.scale('chop_lettuce', [(0, HIDDEN), (0.75 - EPS, HIDDEN), (0.75, SHOWN), (0.8, SHOWN), (4.0, [0.3, 0.6, 0.25]),
                             (4.15, HIDDEN), (6.0, HIDDEN)], 'lin')
    a.scale('chop_shreds', [(0, HIDDEN), (0.9, HIDDEN), (4.0, [1.2, 1.6, 1.2]), (4.6, [1, 1.2, 1]),
                            (4.85, HIDDEN, 'easeInQuad'), (6.0, HIDDEN)], 'lin')
    a.pos('chop_shreds', [(0, [0, 0, 0]), (4.2, [0, 0, 0]), (4.85, [-9, 0, 1], 'easeInQuad'), (4.9, [0, 0, 0]),
                          (6.0, [0, 0, 0])], 'lin')
    a.rot('torso', [(0, [10, 0, 0]), (5.1, [10, 0, 0]), (5.4, [-6, 0, 0]), (5.8, [-6, 0, 0]), (6.0, [10, 0, 0])])
    a.rot('head', [(0, [18, 0, 0]), (5.1, [18, 0, 0]), (5.4, [-10, 0, 0]), (5.8, [-10, 0, 0]), (6.0, [18, 0, 0])])
    a.rot('tail', osc(0.8, 4.0, 0.4, [8, 10, 0], [8, -10, 0]) + [(5.5, [-10, 0, 0]), (6.0, [8, 10, 0])])
    a.rot('ear_l', [(0, [0, 0, 0]), (5.4, [0, 0, 0]), (5.5, [0, 0, 18]), (5.6, [0, 0, 0]), (6.0, [0, 0, 0])])
    for i in range(16):
        a.sound(round(0.9 + 0.2 * i, 2), 'chop')
    a.sound(0.45, 'leaf').sound(4.4, 'swish').sound(5.5, 'sigh')
    return a


def g_wash():
    """5.0 s loop. Takes a tomato from the basket, scrubs it in the sink, holds it up to check it
    shines, tosses it into the bowl, shakes off his gloves."""
    a = G('wash', 5.0, True)
    a.scale('sink_station', [(0, SHOWN)], 'lin')
    a.scale('brush', [(0, SHOWN)], 'lin')
    reach = [-96, 30, 0]          # right arm out to the basket on his right
    a.rot('arm_r', [(0, [-40, 0, 6]), (0.35, reach, 'easeInOutSine'), (0.5, reach), (0.9, WASH_R, 'easeInOutSine')]
          + [(round(1.0 + 0.15 * i, 2), [WASH_R[0], WASH_R[1], 10 if i % 2 else -10]) for i in range(15)]
          + [(3.2, [-150, -20, 0], 'easeInOutSine'), (3.75, [-150, -20, 0]), (4.05, [-120, -30, 0], 'easeInQuad'),
             (4.2, [-60, -36, 0], 'easeOutQuad'), (4.5, [-40, 0, 6]), (4.6, [-40, 0, 30]), (4.7, [-40, 0, 6]),
             (4.8, [-40, 0, 30]), (5.0, [-40, 0, 6])], 'lin')
    a.rot('arm_l', [(0, [-40, 0, -6]), (0.6, [-40, 0, -6]), (0.9, WASH_L, 'easeInOutSine')]
          + [(round(1.0 + 0.1 * i, 2), [WASH_L[0] + (6 if i % 2 else -6), WASH_L[1] + (10 if i % 2 else -10), 0]) for i in range(22)]
          + [(3.4, [-40, 0, -6], 'easeInOutSine'), (4.5, [-40, 0, -6]), (4.6, [-40, 0, -30]), (4.7, [-40, 0, -6]),
             (4.8, [-40, 0, -30]), (5.0, [-40, 0, -6])], 'lin')
    a.vis('tomato', False, [(0.45, True), (4.25, False)])
    # the toss: the tomato leaves his hand on an arc to the bowl front-left
    a.pos('tomato', [(0, [0, 0, 0]), (4.05, [0, 0, 0]), (4.25, [0, 6, 2], 'easeOutQuad')], 'lin')
    a.rot('torso', [(0, [6, 0, 0]), (0.9, [22, 0, 0], 'easeInOutSine'), (3.0, [22, 0, 0]), (3.3, [0, 0, 0]), (5.0, [6, 0, 0])])
    a.rot('head', [(0, [0, 0, 0]), (0.9, [14, 0, 0]), (3.0, [14, 0, 0]), (3.3, [-16, 0, 8]), (3.75, [-16, 0, -8]),
                   (4.0, [0, 20, 0]), (4.4, [0, 20, 0]), (5.0, [0, 0, 0])])
    a.rot('tail', osc(0, 5.0, 0.5, [6, 8, 0], [6, -8, 0]))
    a.pos('root', [(0, [0, 0, 0]), (3.75, [0, 0, 0]), (3.85, [0, 0.8, 0]), (3.95, [0, 0, 0]), (5.0, [0, 0, 0])])
    a.sound(0.5, 'pick').sound(1.0, 'splash').sound(1.6, 'scrub').sound(2.2, 'scrub').sound(2.8, 'scrub')
    a.sound(3.6, 'squeak').sound(4.6, 'plop').sound(4.6, 'drip')
    return a


def g_look():
    """3.0 s. Peeks out at the customers and gives them a little wave with his yellow glove."""
    a = G('look', 3.0, 'hold')
    a.rot('head', [(0, [0, 0, 0]), (0.4, [0, -70, 0], 'easeInOutSine'), (2.4, [0, -70, 0]), (2.8, [0, 0, 0], 'easeInOutSine'),
                   (3.0, [0, 0, 0])], 'lin')
    a.rot('torso', [(0, [0, 0, 0]), (0.4, [0, -25, 0], 'easeInOutSine'), (2.4, [0, -25, 0]), (2.8, [0, 0, 0]), (3.0, [0, 0, 0])])
    a.rot('arm_l', [(0, [0, 0, -2]), (0.6, [0, 0, -2]), (0.9, [-10, 0, -150], 'easeOutBack')]
          + [(round(1.0 + 0.15 * i, 2), [-10, 0, -150 + (20 if i % 2 else -20)]) for i in range(8)]
          + [(2.4, [-10, 0, -150]), (2.8, [0, 0, -2], 'easeInOutSine'), (3.0, [0, 0, -2])], 'lin')
    for ear, s in (('ear_r', 1), ('ear_l', -1)):
        a.rot(ear, [(0, [0, 0, 0]), (0.5, [0, 0, -14 * s], 'easeOutBack'), (2.4, [0, 0, -14 * s]), (2.8, [0, 0, 0])])
    a.rot('tail', osc(0.6, 2.4, 0.15, [-10, 20, 0], [-10, -20, 0]) + [(3.0, [0, 0, 0])])
    a.sound(0.9, 'hey')
    return a


def g_shocked():
    """2.0 s. The coupon is a fraud. Gerbin jumps out of his skin and drops everything."""
    a = G('shocked', 2.0, 'hold')
    a.pos('root', [(0, [0, 0, 0]), (0.1, [0, -1, 0]), (0.3, [0, 5, 0], 'easeOutQuad'), (0.55, [0, 0, 0], 'easeInQuad'),
                   (2.0, [0, 0, 0])], 'lin')
    for arm, s in (('arm_r', 1), ('arm_l', -1)):
        a.rot(arm, [(0, [-40, 0, 6 * s]), (0.3, [-170, 0, 30 * s], 'easeOutBack'), (1.2, [-170, 0, 30 * s]),
                    (1.6, [-40, 0, 20 * s], 'easeInOutSine'), (2.0, [-40, 0, 20 * s])], 'lin')
    for ear, s in (('ear_r', 1), ('ear_l', -1)):
        a.rot(ear, [(0, [0, 0, 0]), (0.25, [0, 0, -40 * s], 'easeOutBack'), (2.0, [0, 0, -30 * s])], 'lin')
    a.rot('tail', [(0, [0, 0, 0]), (0.25, [-60, 0, 0], 'easeOutBack'), (2.0, [-50, 0, 0])], 'lin')
    a.rot('head', [(0, [0, 0, 0]), (0.3, [-20, 0, 0]), (1.2, [-10, -40, 0]), (2.0, [-10, -40, 0])])
    a.sound(0.1, 'yelp')
    return a


def g_cower():
    """1.2 s loop. Crouched behind the counter with his arms over his horns, shaking."""
    a = G('cower', 1.2, True)
    a.pos('root', [(round(0.06 * i, 2), [0.25 if i % 2 else -0.25, -3, 0]) for i in range(21)], 'lin')
    for leg in ('leg_r', 'leg_l'):
        a.rot(leg, [(0, [-50, 0, 0])], 'lin')
    a.rot('torso', [(0, [30, 0, 0])], 'lin')
    a.pos('torso', [(0, [0, 0, -1.5])], 'lin')
    for arm, s in (('arm_r', 1), ('arm_l', -1)):
        a.rot(arm, [(0, [-160, -40 * s, 0]), (0.6, [-156, -40 * s, 4 * s]), (1.2, [-160, -40 * s, 0])])
    for ear, s in (('ear_r', 1), ('ear_l', -1)):
        a.rot(ear, [(0, [0, 0, 30 * s])], 'lin')
    a.rot('tail', [(0, [40, 0, 0])], 'lin')
    a.rot('head', [(0, [20, 0, 0])], 'lin')
    return a


def g_carry():
    """0.8 s loop. Walking over with the body pillow hugged to his chest (the renderer puts it on the
    `pillow` bone), arms wrapped round it, head down, a little shy."""
    a = G('carry', 0.8, True)
    a.scale('pillow', [(0, SHOWN)], 'lin')
    a.rot('leg_r', [(0, [24, 0, 0]), (0.4, [-24, 0, 0]), (0.8, [24, 0, 0])])
    a.rot('leg_l', [(0, [-24, 0, 0]), (0.4, [24, 0, 0]), (0.8, [-24, 0, 0])])
    a.rot('arm_r', [(0, [-62, -38, 0])], 'lin')
    a.rot('arm_l', [(0, [-62, 38, 0])], 'lin')
    a.pos('root', [(0, [0, 0, 0]), (0.2, [0, 0.6, 0]), (0.4, [0, 0, 0]), (0.6, [0, 0.6, 0]), (0.8, [0, 0, 0])])
    a.rot('root', [(0, [0, 0, -2]), (0.4, [0, 0, 2]), (0.8, [0, 0, -2])])
    a.rot('head', [(0, [14, 0, 0])], 'lin')
    a.rot('tail', [(0, [10, 16, 0]), (0.4, [10, -16, 0]), (0.8, [10, 16, 0])])
    a.pos('pillow', [(0, [0, 0, 0]), (0.2, [0, 0.4, 0]), (0.4, [0, 0, 0]), (0.6, [0, 0.4, 0]), (0.8, [0, 0, 0])])
    return a


def g_give():
    """3.0 s (GerbinState.GIVE). Holds the pillow out to you at arm's length with both hands, eyes on
    the floor, ears down (0.2-0.8); you take it (1.5 s: it leaves his hands); he twiddles his thumbs, a
    quick wave, and he is off."""
    a = G('give', 3.0, 'hold')
    for arm, s in (('arm_r', 1), ('arm_l', -1)):
        a.rot(arm, [(0, [-62, -38 * s, 0]), (0.6, [-96, -12 * s, 0], 'easeInOutSine'), (1.5, [-96, -12 * s, 0]),
                    (1.8, [-50, -30 * s, 0], 'easeInOutSine'), (2.0, [-56, -36 * s, 0]), (2.2, [-50, -30 * s, 0]),
                    (2.4, [-56, -36 * s, 0]), (3.0, [-10, 0, 4 * s], 'easeInOutSine')], 'lin')
    a.pos('pillow', [(0, [0, 0, 0]), (0.6, [0, 1.5, -4], 'easeInOutSine'), (1.45, [0, 1.5, -4]), (1.5, [0, 1.5, -9], 'easeOutQuad')], 'lin')
    a.scale('pillow', [(0, SHOWN), (1.5 - EPS, SHOWN), (1.5, HIDDEN), (3.0, HIDDEN)], 'lin')
    a.rot('torso', [(0, [0, 0, 0]), (0.6, [16, 0, 0], 'easeInOutSine'), (1.5, [16, 0, 0]), (1.9, [0, 0, 0]), (3.0, [0, 0, 0])])
    a.rot('head', [(0, [14, 0, 0]), (0.6, [30, -20, 0], 'easeInOutSine'), (1.5, [30, -20, 0]), (1.9, [6, 0, 0]), (3.0, [0, 0, 0])])
    for ear, s in (('ear_r', 1), ('ear_l', -1)):
        a.rot(ear, [(0, [0, 0, 0]), (0.5, [0, 0, 26 * s]), (1.9, [0, 0, 26 * s]), (2.2, [0, 0, 0])])
    a.rot('tail', [(0, [0, 0, 0]), (0.6, [20, 30, 0]), (1.2, [20, -30, 0]), (1.9, [0, 0, 0]), (3.0, [0, 0, 0])])
    a.sound(1.5, 'pick').sound(2.6, 'hey')
    return a


GERBIN = [g_idle, g_walk, g_chop, g_wash, g_look, g_shocked, g_cower, g_carry, g_give]


# ===================================================================== the boss

class B(Pinned):
    # the phase-two parts are pinned too: only the "form" controller (class F) shows them
    # the blush too: he only goes red while he drinks (chug, the handle, a swig), fading out after
    pins = ['blush', 'bottle', 'handle', 'big_spatula', 'molotov', 'lighter', 'keys', 'sweat', 'tears', 'potato_gun',
            'blood', 'hand_blood', 'butter', 'fry_crown', 'wing_r', 'wing_l', 'giant_shaker', 'torch', 'salt_shaker',
            'comal', 'cleaver_r', 'cleaver_l', 'tortilla', 'brick', 'tot', 'lid_r', 'lid_l', 'p3_guitar', 'p3_guitar_carry',
            # phase four's (papon_muertos; the hammer on papon_ascended too): client/BossModel.spiritProps shows them
            'spirit_hammer', 'penacho', 'aztec_bow', 'bow_drawn', 'aztec_arrow', 'scar', 'scar_blood', 'scar_a', 'scar_b', 'scar_c',
            # what he wears at his window (b_truck)
            'toque', 'mustache', 'fraud_coupon'] + cantina.BONES

    def compile(self):
        a = super().compile()
        # the hammer's wrist (d_martillo snaps it): at rest everywhere else, or one animation's angle would stay on the next
        a['bones'].setdefault('spirit_hammer', {}).setdefault('rotation', {'0.0': {'vector': [0, 0, 0]}})
        # the requinto: hitched up on his belly in scene 4 only (slung)
        a['bones'].setdefault('p3_guitar', {}).setdefault('position', {'0.0': {'vector': [0, 0, 0]}})
        return a


ANGRY_R = [0, 0, 18]
ANGRY_L = [0, 0, -18]
DRINK_R = [-92, -25, 0]        # right fist in front of his mouth (arm stretched 1.6x)
BOTTLE_UP = [-55, 0, 0]        # the bottle turned up off the fist: cap at his lips, bottom in the air
SPAT_UP = [-170, 30, 40]       # spatula raised behind his head
CROUCH = 40


def angry(a, t=0):
    for brow, ang in (('brow_r', ANGRY_R), ('brow_l', ANGRY_L)):
        a.pos(brow, [(t, [0, -0.8, 0])], 'lin')
        a.rot(brow, [(t, ang)], 'lin')
    return a


def drunk_sway(a, length, amount=5):
    a.rot('root', [(0, [0, 0, -amount]), (length / 2, [0, 0, amount]), (length, [0, 0, -amount])])


def chug(a, prop, t0, t1, glugs):
    """Arm up, the bottle turned up, its liquid draining from t0 to t1, a glug per gulp, the body
    swelling with each one."""
    a.scale(prop + '_liquid', [(0, SHOWN), (t0, SHOWN), (t1, [1, 0, 1])], 'lin')
    for i in range(glugs):
        t = t0 + (t1 - t0) * (i + 0.5) / glugs
        a.sound(round(t, 2), 'glug')


# at the truck: px at his scale, 10.67 to a block
TOES, COUNTER = [0, 3.2, -2.1], [0, 5.3, -20.3]
AT_YOU, BACK_R, BACK_L = [-84, 0, 0], [52, 0, 34], [52, 0, -34]      # "Do you even know": his fist down at you; "who I AM": bent right over at you, both fists flung back
FIST_R, FIST_L = [18, 0, 46], [18, 0, -46]                  # on his hips


TRUCK_RIG = {'parent': {'arm_r': 'torso', 'arm_l': 'torso', 'toque': 'torso'}, 'role': {'arm_r': 'arm', 'arm_l': 'arm', 'toque': 'hang'}, 'lead': ['torso', 'arm_r', 'arm_l'], 'arms': ('arm_r', 'arm_l')}


def coupon_at(x, y, z):
    """The coupon's position key for its middle at x y z in the truck's own blocks (the window 0 0 0, out +z: Cinematic.set); he stands at 0 1 -2.6."""
    k = 1.5 / 16
    return [round(x / k - 10, 2), round((y - 1) / k - 4.5, 2), round(-(z + 2.6) / k + 6, 2)]


def spoken(line, at, rate=0.05):
    """(time, loudness 0..1) of a recorded line said at `at` s, eased: what his body does with his words."""
    env = BEATS_FILE['lines'][line]['env']
    n, out, v = BEATS_FILE['lines'][line]['len'], [], 0.0
    for i in range(int(n / rate) + 5):
        x = env[min(len(env) - 1, int(i * rate / n * len(env)))] if i * rate < n else 0.0
        v += (x - v) * 0.5
        out.append((at + i * rate, v))
    return out


def b_truck():
    """The unmasking (BossState.TRUCK), cut to his lines (beats truck.*). The little one's coupon floats up over the counter and stops in front of his
    face, upside down; a flick of the hand; he reads it where it hangs. It goes down with him to the little one; his scream blows it away. Hat and
    mustache off in one pull at the lens; up on the counter in his pose; caught, the pose does not move at all (his eyes do: client/BossFace); the
    arms come down; one hand goes up. Nothing snaps at a cut: every move runs through it. Then acting.act (follow-through), breath and the words."""
    def T(k, more=0.0):
        return round(beat('truck.' + k, 100) + more, 3)
    out, give, take, look, stop, half, blank, lean, where, turn, line, eyes, fraud, rip, counter, who, tilt, frozen, down, up, end = (
        T(k) for k in ('out', 'give', 'take', 'look', 'stop', 'half', 'blank', 'lean', 'where', 'turn', 'line', 'eyes', 'fraud', 'rip', 'counter', 'who', 'tilt', 'frozen', 'down', 'up', 'end'))
    a = B('truck', end, 'hold')
    know, am = round(who + .02, 2), round(who + .62 * BEATS_FILE['lines']['truck_who']['len'], 2)      # the jab at you; "I AM"
    boss = round(T('manager') + .3 * BEATS_FILE['lines']['truck_manager']['len'], 2)                  # "MANAGER"
    off, gone, land = round(rip + .3, 2), round(rip + 1.0, 2), round(counter + .2, 2)      # both come away; both out of the picture; on the counter
    a.vis('toque', True, [(gone, False)]).vis('mustache', True, [(gone, False)]).vis('fraud_coupon', False, [(out, True), (rip, False)])

    # ---- the coupon (never in a hand: tools/gen_vendor.held_coupon)
    c, up_, read = coupon_at, [-68, 0, 0], (-.12, 1.95, -.5)
    hang = [(round(take + .2 * i, 2), c(read[0], read[1] + .03 * math.sin(i * .75), read[2])) for i in range(2, int((lean - take) / .2))]
    a.pos('fraud_coupon', [(0, c(0, .9, .3)), (out, c(0, .9, .3)), (out + .22, c(0, 1.3, -.08), 'easeOutBack'), (give, c(0, 1.25, -.08)), (give + .17, c(0, 1.12, 0), 'easeInOutSine'),
                           (give + .75, c(.12, 2.5, -.15), 'easeOutQuad'), (take, c(*read), 'easeInOutSine')] + hang +
          [(lean, c(*read)), (lean + .6, c(-.42, 1.98, -.1), 'easeInOutSine'), (turn, c(-.42, 1.95, -.1)), (turn + .6, c(-.62, 2.0, -.45), 'easeInOutSine'), (fraud, c(-.62, 2.0, -.45)),
           (fraud + .16, c(-.7, 2.15, .3)), (fraud + .5, c(-1.3, 1.9, 2.2)), (rip, c(-2.2, .6, 4.5)), (end, c(-2.2, .6, 4.5))], 'lin')
    a.rot('fraud_coupon', [(0, up_), (out, [-68, -410, 0]), (out + .3, [-68, -50, 0], 'easeOutQuad'), (give + .1, [-68, -50, 0]), (give + .4, up_, 'easeInOutSine'), (take, [-62, 0, 540], 'easeInOutSine'), (take + .3, [-62, 0, 540]),
                           (take + .5, [-62, 0, 735], 'easeOutQuad'), (take + .7, [-62, 0, 720], 'easeInOutSine'), (lean, [-62, 0, 720]), (lean + .6, [-66, 180, 720], 'easeInOutSine'), (turn, [-66, 180, 720]),
                           (turn + .6, [-62, 20, 720], 'easeInOutSine'), (fraud, [-62, 20, 720]), (fraud + .5, [-500, 60, 1000]), (rip, [-900, 90, 1300]), (end, [-900, 90, 1300])], 'lin')

    a.pos('root', [(0, [0, 0, 0]), (fraud - .3, [0, 0, 0]), (fraud - .04, [0, -1, 1.5], 'easeInOutSine'), (fraud + .08, TOES, 'easeOutQuad'), (rip, TOES), (counter - .15, [0, 0, -2.1], 'easeInOutSine'),
                   (counter + .02, [0, 8.5, -15], 'easeOutQuad'), (land, COUNTER, 'easeInQuad'), (end, COUNTER)], 'lin')
    a.rot('root', [(0, [0, 0, 0])], 'lin')

    # he works at the griddle's edge, sees the little one dig, follows the thing up; reads; the rest is the lines
    torso = [(0, [4, 0, 0]), (.5, [5, 0, 2.5], 'easeInOutSine'), (1.0, [5, 0, -2], 'easeInOutSine'), (out + .1, [10, 0, 0], 'easeInOutSine'), (give + .3, [15, 0, 0], 'easeInOutSine'),
             (take, [-3, 0, 0], 'easeInOutSine'), (take + .35, [-2, 0, 7], 'easeInOutSine'), (take + .6, [5, 0, 0], 'easeOutBack'), (look, [6, 0, 0]), (stop, [9, 0, 0], 'easeInOutSine'),
             (half, [10, 0, 0]), (blank, [4, 0, 0], 'easeInOutSine'), (lean - .1, [0, 0, 0], 'easeInOutSine'), (lean + .6, [26, 0, 0], 'easeInOutSine'), (turn, [27, 0, 0]),
             (turn + .8, [17, 0, 0], 'easeInOutSine'), (line, [14, 0, 0]), (line + .9, [0, 0, 0], 'easeInOutSine'), (eyes, [2, 0, 0]), (fraud - .45, [5, 0, 0], 'easeInOutSine'),
             (fraud - .04, [-7, 0, 0], 'easeInOutSine'), (fraud + .1, [13, 0, 0], 'easeOutBack')]
    t, i = fraud + .12, 0
    while t < rip - .2:                                         # shaking with it
        t, i = round(t + .08, 2), i + 1
        torso.append((t, [10 + (i % 3) * .8, 0, 1.5 if i % 2 else -1.5]))
    torso += [(rip, [8, 0, 0], 'easeInOutSine'), (off - .05, [17, 0, 3], 'easeInOutSine'), (off + .12, [-13, 0, -5], 'easeOutBack'), (counter - .15, [22, 0, 0], 'easeInOutSine'),
              (land, [20, 0, 0], 'easeInOutSine'), (who - .1, [8, 0, 0], 'easeInOutSine'), (know + .12, [25, 0, 0], 'easeOutBack'), (know + .4, [21, 0, 2]), (know + .55, [26, 0, -2], 'easeOutQuad'), (am - .14, [6, 0, 0], 'easeInOutSine'),
              (am + .06, [31, 0, 0], 'easeOutBack'), (frozen, [28, 0, 0]), (down, [28, 0, 0]), (down + .7, [5, 0, 0], 'easeInOutSine'),
              (up, [15, 0, 0], 'easeInOutSine'), (boss - .06, [17, 0, 0]), (boss + .1, [-13, 0, 0], 'easeOutBack'), (end, [-12, 0, 0])]
    a.rot('torso', torso, 'lin')

    hip_l, hip_r = [0, 0, -30], [0, 0, 30]
    a.rot('arm_l', [(0, [0, 0, -10]), (.5, [-14, 0, -16], 'easeInOutSine'), (out + .1, [0, 0, -12], 'easeInOutSine'), (take, [-10, 0, -24], 'easeInOutSine'), (look, hip_l, 'easeInOutSine'), (stop, hip_l),
                    (blank, [0, 0, -14], 'easeInOutSine'), (lean, [0, 0, -10]), (lean + .6, [-52, 0, -14], 'easeInOutSine'), (turn, [-52, 0, -14]), (line, [-10, 0, -8], 'easeInOutSine'),
                    (fraud - .3, [0, 0, -8]), (fraud - .04, [12, 0, -14], 'easeInOutSine'), (fraud + .12, [-20, 0, -52], 'easeOutBack'), (rip, [-30, 0, -46]), (off - .06, [-132, 24, 0], 'easeInOutSine'),
                    (off + .12, [-116, 0, -44], 'easeOutQuad'), (counter - .1, [40, 0, -26], 'easeInOutSine'), (land, [36, 0, -30]), (who, FIST_L, 'easeOutBack'), (am - .14, [-20, 0, -30], 'easeInOutSine'), (am + .06, BACK_L, 'easeOutBack'), (down, BACK_L),
                    (down + .6, [-8, 0, -12], 'easeInOutSine'), (up, [-30, 0, -20], 'easeInOutSine'), (boss - .05, [-34, 0, -24]), (boss + .1, FIST_L, 'easeOutBack'), (end, FIST_L)], 'lin')
    a.rot('arm_r', [(0, [-30, 0, 8]), (.4, [-46, 0, 14], 'easeInOutSine'), (.8, [-30, 0, 6], 'easeInOutSine'), (1.1, [-44, 0, 12], 'easeInOutSine'), (out + .1, [0, 0, 10], 'easeInOutSine'), (take + .1, [-30, 0, 30], 'easeInOutSine'),
                    (take + .34, [-20, 0, 62], 'easeInOutSine'), (take + .46, [-104, 0, 26], 'easeOutQuad'), (look, hip_r, 'easeInOutSine'), (stop + .1, hip_r), (blank + .1, [0, 0, 12], 'easeInOutSine'), (lean + .05, [0, 0, 10]),
                    (lean + .7, [-46, 0, 16], 'easeInOutSine'), (turn + .1, [-46, 0, 16]), (line + .1, [-8, 0, 8], 'easeInOutSine'), (fraud - .3, [0, 0, 8]), (fraud - .04, [14, 0, 20], 'easeInOutSine'),
                    (fraud + .1, [-100, 0, 16], 'easeOutBack'), (rip, [-96, 0, 14]), (off - .06, [-172, 0, -8], 'easeInOutSine'), (off + .12, [-165, 0, 32], 'easeOutQuad'), (counter - .1, [40, 0, 26], 'easeInOutSine'),
                    (land, [36, 0, 30]), (who - .08, [-150, 0, 10], 'easeInOutSine'), (know + .1, AT_YOU, 'easeOutBack'), (know + .38, [-104, 0, 4], 'easeInOutSine'), (know + .5, AT_YOU, 'easeOutQuad'), (am - .14, [-20, 0, 30], 'easeInOutSine'),
                    (am + .06, BACK_R, 'easeOutBack'), (down + .1, BACK_R), (down + .75, [-10, 0, 14], 'easeInOutSine'), (up, [-30, 0, 20], 'easeInOutSine'), (boss - .05, [-34, 0, 24]), (boss + .1, FIST_R, 'easeOutBack'), (end, FIST_R)], 'lin')
    a.pos('arm_r', [(0, [0, 0, 0]), (who - .08, [0, 0, 0]), (know + .1, [-2, 0, -8], 'easeOutBack'), (know + .38, [-1, 1, -3]), (know + .5, [-2, 0, -8], 'easeOutQuad'), (am - .14, [0, 0, 0]), (end, [0, 0, 0])], 'lin')      # clear of his belly
    stretch(a, 'arm_r', [(0, 1), (rip, 1), (off - .06, 1.5), (off + .12, 1.2), (counter, 1), (who, 1), (know + .1, 1.7), (am - .14, 1), (down + .6, 1), (end, 1)])
    stretch(a, 'arm_l', [(0, 1), (rip, 1), (off - .06, 1.3), (off + .12, 1.1), (counter, 1), (end, 1)])

    # off, and at the lens, turning over
    a.pos('toque', [(0, [0, 0, 0]), (off, [0, 0, 0]), (off + .3, [-15, -1, -9], 'easeOutQuad'), (gone, [-34, -14, -34])], 'lin')
    a.rot('toque', [(0, [0, 0, 0]), (off, [0, 0, 0]), (off + .3, [30, 20, -40]), (gone, [140, 60, -150])], 'lin')
    a.pos('mustache', [(0, [0, 0, 0]), (off, [0, 0, 0]), (off + .3, [13, 5, -12], 'easeOutQuad'), (gone, [26, -8, -40])], 'lin')
    a.rot('mustache', [(0, [0, 0, 0]), (off, [0, 0, 0]), (off + .3, [0, 0, -40]), (gone, [40, 0, -260])], 'lin')

    a.scale('body', [(0, [1, 1, 1]), (fraud - .45, [1, 1, 1]), (fraud - .04, [1.07, .93, 1.07], 'easeInOutSine'), (fraud + .06, [.92, 1.1, .92], 'easeOutQuad'), (fraud + .25, [1.05, .97, 1.05]),
                     (fraud + .5, [1, 1, 1]), (counter - .15, [1.12, .86, 1.12], 'easeInOutSine'), (counter + .02, [.92, 1.12, .92], 'easeOutQuad'), (land + .04, [1.12, .87, 1.12], 'easeOutQuad'),
                     (land + .24, [.98, 1.03, .98]), (land + .4, [1, 1, 1]), (down, [1, 1, 1]), (down + .7, [1.03, .96, 1.03], 'easeInOutSine'), (up, [1.05, .93, 1.05]), (boss - .05, [1.07, .9, 1.07]), (boss + .08, [1.06, 1.1, 1.06], 'easeOutQuad'),
                     (boss + .35, [1.07, 1.04, 1.07]), (end, [1.07, 1.04, 1.07])], 'lin')
    for leg, s in (('leg_r', 1), ('leg_l', -1)):
        # (a stamp of one foot on "I AM", of the other on "MANAGER")
        hit = am if s > 0 else boss
        a.rot(leg, [(0, [0, 0, 0]), (counter - .15, [0, 0, 0]), (counter + .02, [-34 - 8 * s, 0, 0]), (land, [0, 0, 0]), (hit - .18, [0, 0, 0]), (hit - .05, [-38, 0, 0], 'easeOutQuad'), (hit + .05, [0, 0, 0], 'easeInQuad'), (end, [0, 0, 0])], 'lin')
    for brow in ('brow_r', 'brow_l'):
        a.pos(brow, [(0, [0, 0, 0])], 'lin').rot(brow, [(0, [0, 0, 0])], 'lin')
    a.acted = (frozen - .3, down, [('truck_look', look), ('truck_where', where), ('truck_fraud', fraud), ('truck_who', who), ('truck_well', T('well')), ('truck_manager', T('manager'))])
    return a


def performed(clip, still, words, rig, seed=0.0):
    """The acting pass on one written clip (acting.act: springs, wind-ups, the arms out of lockstep), then breath and the words in the torso; dead
    still through `still`: his clip's joke."""
    import acting
    n = float(clip['animation_length'])
    acting.act('truck', clip, rig, {'breathe'})
    ch = acting.Channel(clip['bones']['torso']['rotation'])
    ts = [round(i * .05, 2) for i in range(int(n / .05) + 1)]
    quiet = lambda t: min(1.0, max(0.0, (still[0] - t) / .4)) if t < still[0] else min(1.0, max(0.0, (t - still[1]) / .4)) if t > still[1] else 0.0
    said = {}
    for line, at in words:
        for t, v in spoken(line, at):
            said[round(t, 2)] = max(said.get(round(t, 2), 0), v)
    keys = {}
    for t in ts:
        v, q, w = list(ch.at(t)), quiet(t), said.get(t, 0.0)
        v[0] += q * (1.1 * math.sin(2 * math.pi * t / 2.7 + seed) + 3.2 * w)
        v[1] += q * 1.4 * math.sin(2 * math.pi * t / 4.3 + seed)
        v[2] += q * (.7 * math.sin(2 * math.pi * t / 3.5 + seed) + 1.6 * w * math.sin(t * 5.1))
        keys[format(t, '.4g') if t else '0.0'] = {'vector': [round(float(x), 2) for x in v]}
    clip['bones']['torso']['rotation'] = keys
    return clip


def b_leap_out():
    """1.5 s. From the rage crouch: launches out of the serving window head first, arms forward,
    lands in the lane in a three-point slam (1.0 s). The arc itself is the entity's motion."""
    a = angry(B('leap_out', 1.5, 'hold'))
    a.pos('root', [(0, [0, -3.5, 0]), (0.25, [0, -5, 0], 'easeInQuad'), (0.35, [0, 0, 0], 'easeOutQuad'),
                   (1.0, [0, 0, 0]), (1.05, [0, -4, 0], 'easeOutQuad'), (1.5, [0, 0, 0], 'easeInOutSine')], 'lin')
    a.rot('root', [(0, [28, 0, 0]), (0.25, [34, 0, 0]), (0.4, [70, 0, 0], 'easeOutQuad'), (0.8, [50, 0, 0]),
                   (1.0, [10, 0, 0], 'easeInQuad'), (1.05, [30, 0, 0]), (1.5, [0, 0, 0], 'easeInOutSine')], 'lin')
    for arm, s in (('arm_r', 1), ('arm_l', -1)):
        a.rot(arm, [(0, [40, 0, 26 * s]), (0.3, [60, 0, 20 * s]), (0.4, [-170, 0, 10 * s], 'easeOutQuad'),
                    (0.95, [-150, 0, 10 * s]), (1.05, [-60, 0, 50 * s], 'easeOutQuad'), (1.5, [-30, 0, 40 * s])], 'lin')
    for leg in ('leg_r', 'leg_l'):
        a.rot(leg, [(0, [-44, 0, 0]), (0.3, [-50, 0, 0]), (0.4, [40, 0, 0], 'easeOutQuad'), (0.95, [10, 0, 0]),
                    (1.05, [-50, 0, 0]), (1.5, [0, 0, 0])], 'lin')
    a.scale('body', [(0, [1.18, 0.82, 1.18]), (0.3, [1.25, 0.75, 1.25]), (0.4, [0.85, 1.25, 0.85], 'easeOutQuad'),
                     (0.9, [0.95, 1.08, 0.95]), (1.02, [1.3, 0.72, 1.3], 'easeOutQuad'), (1.25, [0.97, 1.03, 0.97]),
                     (1.5, [1, 1, 1])], 'lin')
    a.sound(0.35, 'whoosh').sound(1.0, 'slam')
    return a


def b_chug():
    """The tequila (BossState.CHUG), on the beats tequila.*. Both hands go behind his back and come out with two empty glasses; one is for you, he is all
    manners; then he claps them to pieces on "CHEERS". The same nowhere has a bottle in it: all of it, down. One drop left; over his shoulder with it. Then
    he tells off the wrong one of three of you. (The glasses and their pieces: cantina.py.)"""
    def T(k, more=0.0):
        return round(beat('tequila.' + k, 100) + more, 3)
    reach, out, offer, hold, you, eyes, wide, clap, bottle, up, through, drained, empty, drip, toss, dizzy, wrong, lives, look, end = (
        T(k) for k in ('reach', 'out', 'offer', 'hold', 'you', 'eyes', 'wide', 'salud', 'bottle', 'up', 'through', 'drained', 'empty', 'drip', 'toss', 'dizzy', 'wrong', 'lives', 'look', 'end'))
    a = B('chug', end, 'hold')
    LIPS = [-62, 0, 50]                                                     # the neck in his mouth, the bottle straight out and up
    behind, gone = bottle + .42, round(toss + .2, 2)                        # (gone: out of his hand)
    a.vis('cup_r', False, [(out - .06, True), (clap, False)]).vis('cup_l', False, [(out - .06, True), (clap, False)])
    a.vis('bottle', False, [(behind, True), (gone, False)])

    # ---- the arms: down and panting; behind him; there they are; one to you; open; CLAP
    BACK_R, BACK_L, SHOW_R, SHOW_L = [58, 0, 14], [58, 0, -14], [-78, 0, 18], [-78, 0, -18]
    THUMP, ON_YOU = [-74, -54, 0], [-88, 0, 0]
    a.rot('arm_r', [(0, [-30, 0, 40]), (.35, [-10, 0, 52], 'easeOutQuad'), (.7, [-6, 0, 22], 'easeInOutSine'), (reach, [-4, 0, 20]), (reach + .22, BACK_R, 'easeInOutSine'), (out - .1, BACK_R), (out + .1, SHOW_R, 'easeOutBack'), (offer, [-72, 0, 20]),
                    (hold + .1, [-50, 0, 14], 'easeInOutSine'), (eyes, [-50, 0, 14]), (wide - .1, [-56, 0, 16]), (wide + .3, [-66, 0, 92], 'easeOutBack'), (clap - .12, [-66, 0, 98]), (clap, [-84, -46, 0], 'easeInQuad'), (clap + .3, [-70, -20, 0], 'easeOutQuad'),
                    (bottle, [-20, 0, 16], 'easeInOutSine'), (bottle + .2, BACK_R, 'easeInOutSine'), (behind, BACK_R), (behind + .18, [-120, 0, 30], 'easeOutBack'), (up - .3, [-112, 0, 24]), (up, THUMP, 'easeInOutSine'), (drained, THUMP),
                    (empty + .1, [-84, 0, 22], 'easeInOutSine'), (drip - .5, [-84, 0, 22]), (drip - .4, [-78, 0, 22]), (drip - .3, [-88, 0, 22]), (drip - .2, [-78, 0, 22]), (drip - .1, [-86, 0, 22]), (toss - .2, [-84, 0, 22]),
                    (toss, [-70, 0, 16], 'easeInOutSine'), (toss + .2, [-196, 0, 14], 'easeOutQuad'), (dizzy, [-40, 0, 26], 'easeInOutSine'), (wrong, [-20, 0, 30], 'easeInOutSine'), (lives - .1, [-140, 0, 20], 'easeOutQuad'),
                    (lives + .1, ON_YOU, 'easeOutBack'), (look, ON_YOU), (look + .5, [-80, 26, 6], 'easeInOutSine'), (look + .9, [-60, 0, 14], 'easeInOutSine'), (end, [-54, 0, 16])], 'lin')
    a.rot('arm_l', [(0, [-30, 0, -40]), (.35, [-10, 0, -52], 'easeOutQuad'), (.7, [-6, 0, -22], 'easeInOutSine'), (reach, [-4, 0, -20]), (reach + .22, BACK_L, 'easeInOutSine'), (out - .06, BACK_L), (out + .14, SHOW_L, 'easeOutBack'), (offer, [-72, 0, -20]),
                    (hold, [-86, 0, -2], 'easeOutBack'), (you, [-84, 0, -2]), (eyes, [-84, 0, -2]), (wide - .1, [-74, 0, -8]), (wide + .3, [-66, 0, -92], 'easeOutBack'), (clap - .12, [-66, 0, -98]), (clap, [-84, 46, 0], 'easeInQuad'),
                    (clap + .3, [-70, 20, 0], 'easeOutQuad'), (bottle, [-20, 0, -16], 'easeInOutSine'), (behind + .2, [10, 0, -40], 'easeOutBack'), (up, [10, 0, -46]), (up + .6, [-30, 0, -86], 'easeInOutSine'), (up + 1.2, [-10, 0, -54], 'easeInOutSine'),
                    (up + 1.8, [-30, 0, -90], 'easeInOutSine'), (up + 2.5, [-10, 0, -54], 'easeInOutSine'), (up + 3.2, [-32, 0, -96], 'easeInOutSine'), (drained, [-10, 0, -40], 'easeInOutSine'), (empty + .2, [0, 0, -16], 'easeInOutSine'), (toss, [0, 0, -18]),
                    (toss + .25, [20, 0, -54], 'easeOutBack'), (dizzy, [0, 0, -30], 'easeInOutSine'), (wrong + .4, [0, 0, -58], 'easeInOutSine'), (lives + .8, [-10, 0, -30], 'easeInOutSine'), (lives + 1.7, [6, 0, -70], 'easeInOutSine'), (look, [0, 0, -26], 'easeInOutSine'),
                    (end, [0, 0, -20])], 'lin')
    stretch(a, 'arm_r', [(0, 1), (out - .1, 1), (out + .1, 1.35), (hold, 1.2), (wide, 1.2), (wide + .3, 1.4), (clap, 1.5), (bottle, 1), (behind, 1), (behind + .18, 1.5), (up, 1.2), (drained, 1.2), (empty + .1, 1.6), (toss + .2, 1.4), (dizzy, 1), (lives, 1), (lives + .1, 1.7), (look, 1.7), (end, 1)])
    stretch(a, 'arm_l', [(0, 1), (out - .1, 1), (out + .14, 1.35), (offer, 1.35), (hold, 1.9), (wide - .1, 1.9), (wide + .3, 1.4), (clap, 1.5), (bottle, 1), (end, 1)])
    a.pos('arm_r', [(0, [0, 0, 0]), (clap - .12, [0, 0, 0]), (clap, [-1, 0, -5]), (clap + .3, [-1, 0, -4]), (bottle, [0, 0, 0]), (up - .3, [0, 0, 0]), (up, [2, 0, -6]), (drained, [2, 0, -6]), (empty + .1, [0, 0, 0]), (lives - .1, [0, 0, 0]), (lives + .1, [-1, 0, -8]), (look, [-1, 0, -8]), (look + .8, [0, 0, 0]), (end, [0, 0, 0])], 'lin')
    a.pos('arm_l', [(0, [0, 0, 0]), (clap - .12, [0, 0, 0]), (clap, [1, 0, -5]), (clap + .3, [1, 0, -4]), (bottle, [0, 0, 0]), (end, [0, 0, 0])], 'lin')
    # upright whatever his arm does; his own a little tipped, he is a man of the world
    a.rot('cup_r', [(0, [78, 0, 0]), (offer, [72, 0, -20]), (hold + .1, [50, 0, -14], 'easeInOutSine'), (wide - .1, [56, 0, -16]), (wide + .3, [30, 0, -60]), (clap, [80, 0, 0])], 'lin')
    a.rot('cup_l', [(0, [78, 0, 0]), (offer, [72, 0, 20]), (hold, [84, 0, 2], 'easeInOutSine'), (wide - .1, [74, 0, 8]), (wide + .3, [30, 0, 60]), (clap, [80, 0, 0])], 'lin')
    for n, s in (('cup_r', -1), ('cup_l', 1)):
        a.pos(n, [(0, [0, -2, 0]), (end, [0, -2, 0])], 'lin')

    # ---- the clap's pieces: out at the lens and down
    for i, n in enumerate(cantina.PIECES):
        x, y, z = (-1) ** i * (3 + 3.2 * (i % 3)), 7 + 3 * (i % 4), -13 - 3.5 * (i % 3)
        a.vis(n, False, [(clap, True), (clap + .95, False)])
        a.pos(n, [(0, [0, 12, -11]), (clap, [0, 12, -11])] + [(round(clap + .1 * q, 2), [round(x * .1 * q * 2.2, 2), round(max(0, 12 + y * .1 * q * 4 - 62 * (.1 * q) ** 2), 2), round(-11 + z * .1 * q * 1.6, 2)]) for q in range(1, 10)] + [(end, [0, 0, 0])], 'lin')
        a.rot(n, [(0, [0, 0, 0]), (clap, [0, 40 * i, 60 * i]), (clap + .9, [500 - 90 * i, 300, 700 - 200 * i]), (end, [0, 0, 0])], 'lin')

    # ---- the bottle: out by the neck, turned up, drained, turned over, shaken, gone over his shoulder
    a.rot('bottle', [(0, [0, 0, 0]), (behind, [0, 0, 0]), (behind + .18, [30, 0, 0]), (up - .3, [20, 0, 0]), (up, LIPS, 'easeInOutSine'), (drained, LIPS), (empty + .1, [-96, 0, 0], 'easeInOutSine'), (toss, [-96, 0, 0]),
                     (gone, [0, 0, 0], 'easeInOutSine'), (end, [0, 0, 0])], 'lin')
    # in the air: one arc back over his shoulder, turning over once, lazily (the user: "it spins crazy everywhere")
    air = round(dizzy - gone + .1, 2)
    a.vis('flung', False, [(gone, True), (dizzy + .1, False)])
    a.pos('flung', [(0, [0, 0, 0]), (gone - .01, [-2, 33, 5])] + [(round(gone + air * q / 6, 3), [round(-2 - 5 * q / 6, 2), round(33 + 46 * q / 6 - 62 * (q / 6) ** 2, 2), round(5 + 78 * q / 6, 2)]) for q in range(7)] + [(end, [0, 0, 0])], 'lin')
    a.rot('flung', [(0, [0, 0, 0]), (gone - .01, [-196, 0, 0]), (gone, [-196, 0, 0]), (gone + air, [-420, 0, 0]), (end, [-420, 0, 0])], 'lin')
    a.scale('bottle_liquid', [(0, SHOWN), (up, SHOWN), (drained, [1, 0, 1]), (end, [1, 0, 1])], 'lin')
    a.vis('drop', False, [(drip, True), (drip + .4, False)])
    a.pos('drop', [(0, [-10, 13, -11]), (drip, [-10, 13, -11]), (drip + .1, [-10, 12.4, -11]), (drip + .4, [-10, -1, -11], 'easeInQuad'), (end, [-10, 0, -11])], 'lin')

    # ---- the rest of him
    torso = [(0, [0, 0, 0]), (.2, [12, 0, 6], 'easeInOutSine'), (.6, [9, 0, 0], 'easeInOutSine'), (reach, [10, 0, 0]), (reach + .22, [2, 0, 5], 'easeInOutSine'), (out - .1, [2, 0, -5], 'easeInOutSine'), (out + .1, [-5, 0, 0], 'easeOutBack'), (offer, [-2, 0, 0]),
             (hold, [15, 0, 0], 'easeOutBack'), (you, [15, 0, 0]), (eyes, [14, 0, 0]), (wide - .1, [12, 0, 0]), (wide + .3, [-16, 0, 0], 'easeOutBack'), (clap - .12, [-18, 0, 0]), (clap, [18, 0, 0], 'easeInQuad'), (clap + .35, [10, 0, 0], 'easeOutQuad'),
             (bottle + .2, [4, 0, 8], 'easeInOutSine'), (behind + .18, [-6, 0, -4], 'easeOutBack'), (up, [-27, 0, 0], 'easeInOutSine'), (drained, [-33, 0, 0]), (empty + .1, [2, 0, 0], 'easeInOutSine'), (drip - .1, [7, 0, 4], 'easeInOutSine'),
             (toss - .1, [6, 0, 4]), (toss + .2, [-10, 0, -10], 'easeOutBack'), (dizzy, [4, 0, 8], 'easeInOutSine')]
    t, i = dizzy, 0
    while t < lives - .5:                                                    # the ground will not keep still
        t, i = round(t + .55, 2), i + 1
        torso.append((t, [5 + 4 * (i % 2), 0, -11 if i % 2 else 11], 'easeInOutSine'))
    torso += [(lives - .1, [-8, 0, 4], 'easeInOutSine'), (lives + .1, [20, 0, -3], 'easeOutBack'), (lives + .9, [15, 0, 8], 'easeInOutSine'), (lives + 1.6, [20, 0, -8], 'easeInOutSine'), (look, [14, 0, 5], 'easeInOutSine'),
              (look + .5, [8, 0, -9], 'easeInOutSine'), (end, [12, 0, 0], 'easeInOutSine')]
    a.rot('torso', torso, 'lin')
    a.rot('root', [(0, [0, 0, 0]), (lives - .1, [0, 0, 0]), (lives + .1, [0, WRONG, 0], 'easeOutBack'), (look + .1, [0, WRONG, 0]), (look + .7, [0, 0, 0], 'easeInOutSine'), (end, [0, 0, 0])], 'lin')
    a.pos('root', [(0, [0, 0, 0]), (clap - .12, [0, 0, 0]), (clap - .04, [0, 1.6, 0], 'easeOutQuad'), (clap + .04, [0, 0, 0], 'easeInQuad'), (dizzy, [0, 0, 0]), (dizzy + .6, [1.6, 0, 0], 'easeInOutSine'), (dizzy + 1.3, [-1.8, 0, 1], 'easeInOutSine'), (wrong, [0, 0, 0], 'easeInOutSine'),
                   (end, [0, 0, 0])], 'lin')
    gulps = 9
    a.scale('body', [(0, [1, 1, 1]), (.6, [1.05, .95, 1.05], 'easeOutQuad'), (.75, [1, 1, 1]), (clap - .1, [.94, 1.07, .94]), (clap + .04, [1.1, .92, 1.1], 'easeOutQuad'), (clap + .3, [1, 1, 1]), (up, [1, 1, 1])]
            + [k for i in range(gulps) for k in ((round(up + (drained - up) * (i + .45) / gulps, 2), [1.03 + .012 * i, 1.0, 1.03 + .012 * i]), (round(up + (drained - up) * (i + .8) / gulps, 2), [1.0 + .011 * i, 1.03, 1.0 + .011 * i]))]
            + [(empty + .2, [1.1, 1, 1.1]), (toss + .1, [1.12, .94, 1.12], 'easeOutQuad'), (toss + .4, [1.05, 1, 1.05]), (end, [1.05, 1, 1.05])], 'lin')
    a.scale('blush', [(0, [0, 0, 0]), (up, [0, 0, 0]), (drained, [1.1, 1.6, 1]), (end, [1.1, 1.6, 1])], 'lin')
    for brow in ('brow_r', 'brow_l'):
        a.pos(brow, [(0, [0, 0, 0])], 'lin').rot(brow, [(0, [0, 0, 0])], 'lin')
    a.acted = (-9, -9, [('salud', T('cheers')), ('tequila_lives', lives)])
    return a


WRONG = 66                      # how far off you he is when he tells you off


def b_roar():
    """2.0 s. Arms wide, head back, ROAR (0.3 s). The fight is on."""
    a = angry(B('roar', 2.0, 'hold'))
    for arm, s in (('arm_r', 1), ('arm_l', -1)):
        a.rot(arm, [(0, [-20, 0, 24 * s]), (0.25, [-10, 0, 10 * s]), (0.35, [-60, 0, 110 * s], 'easeOutExpo'),
                    (1.5, [-60, 0, 110 * s]), (2.0, [-20, 0, 30 * s], 'easeInOutSine')], 'lin')
    a.rot('torso', [(0, [0, 0, 0]), (0.25, [14, 0, 0]), (0.35, [-24, 0, 0], 'easeOutExpo')]
          + [(round(0.45 + 0.08 * i, 2), [-24, 0, 2 if i % 2 else -2]) for i in range(13)]
          + [(2.0, [0, 0, 0], 'easeInOutSine')], 'lin')
    a.scale('body', [(0, [1, 1, 1]), (0.25, [1.1, 0.9, 1.1]), (0.35, [0.88, 1.24, 0.88], 'easeOutExpo')]
            + [(round(0.45 + 0.08 * i, 2), [0.9, 1.2, 0.9] if i % 2 else [0.86, 1.25, 0.86]) for i in range(13)]
            + [(2.0, [1, 1, 1], 'easeInOutSine')], 'lin')
    a.rot('wisps', [(round(0.35 + 0.06 * i, 2), [0, 0, 30 if i % 2 else -30]) for i in range(20)])
    a.scale('blush', [(0, [1.1, 1.6, 1]), (1.2, [0, 0, 0])], 'lin')          # the tequila flush fading
    return a


def b_weak():
    """5.2 s (BossState.WEAK, 104 t). Out of the roar he lets his arms down, and with the back of his right hand waves the lot of them away (0.45 s: his light). Then he leans at you,
    head over on one side, fists behind him, as you would to a child (1.1 s: "What's wrong, amigo?"); and over on the other side, further (3.4 s: "weak?"); and up again, very pleased."""
    a = angry(B('weak', 5.2, 'hold'))
    rest = dict(hip=[0, 0, 0], at=[0, -.4, 0], torso=[-4, 0, 0], r=[-14, 0, 34], rr=1.05, l=[-14, 0, -34], lr=1.05, leg_r=[-4, 0, 7], leg_l=[4, 0, -7], body=1.0)
    lean = dict(hip=[4, 6, 5], at=[.6, -.8, -1.6], torso=[13, 8, 9], r=[34, 0, 26], rr=1.05, l=[34, 0, -26], lr=1.05, leg_r=[-10, 0, 8], leg_l=[12, 0, -7], body=1.0)
    fa.poses(a, [
        (0, None, dict(hip=[0, 0, 0], at=[0, 0, 0], torso=[-20, 0, 0], r=[-60, 0, 100], rr=1.1, l=[-60, 0, -100], lr=1.1, leg_r=[0, 0, 6], leg_l=[0, 0, -6], body=1.1)),
        (.26, 'easeInOutSine', dict(rest, torso=[-2, 16, 0], r=[-72, 44, 10], rr=1.25, r_at=[0, 0, -5])),
        (.45, 'strike', dict(rest, torso=[-5, -14, -3], r=[-80, -10, 78], rr=1.45, r_at=[0, 0, -2])),
        (.75, 'easeOutQuad', dict(rest, torso=[-5, -12, -3], r=[-66, -6, 70], rr=1.25, r_at=[0, 0, 0])),
        (1.12, 'easeInOutSine', lean),
        (3.00, 'easeInOutSine', dict(lean, torso=[14, 6, 7], at=[.6, -.6, -1.8])),
        (3.42, 'easeInOutSine', dict(lean, hip=[6, -5, -5], at=[-.6, -.9, -2.4], torso=[17, -7, -10], leg_r=[12, 0, 8], leg_l=[-10, 0, -7])),
        (4.40, 'easeInOutSine', dict(lean, hip=[6, -5, -5], at=[-.6, -.8, -2.6], torso=[18, -8, -11], leg_r=[12, 0, 8], leg_l=[-10, 0, -7])),
        (4.80, 'easeInOutSine', dict(rest, torso=[-9, 0, 0], body=1.04)),
        (5.20, 'easeInOutSine', GUARD_POSE),
    ], wrist=None)
    a.sound(.40, 'swing')
    return fought(a, clear='rl', weapon=None)


def b_rematch():
    """4.5 s. Nobody left (BossState.REMATCH). Still breathing hard he bends over to look at what is left of you; straightens; dusts you off his hands, three
    strokes, one palm past the other; and off his shoulders with a laugh, fists on his hips. (0.7 s: the line. 3.1 s: black.)"""
    a = angry(B('rematch', 4.5, 'hold'))
    look, dust, done = 0.55, 1.55, 2.5
    UP, DOWN = 24, -20                                                      # (the palms go past each other: one up while the other is down)
    def palm(s, up):
        return [-84 - (UP if up else DOWN), -44 * s, 0]
    for arm, s in (('arm_r', 1), ('arm_l', -1)):
        k = [(0, [-18, 0, 26 * s]), (look, [14, 0, 24 * s], 'easeInOutSine'), (1.1, [18, 0, 26 * s], 'easeInOutSine'), (1.3, [-30, 0, 40 * s], 'easeInOutSine'), (dust, palm(s, s > 0), 'easeOutBack')]
        for i in range(1, 6):
            k.append((round(dust + .16 * i, 2), palm(s, (i % 2 == 0) == (s > 0)), 'easeInOutSine'))
        k += [(done, [-62, 0, 74 * s], 'easeOutBack'), (done + .35, FIST_R if s > 0 else FIST_L, 'easeInOutSine'), (4.5, FIST_R if s > 0 else FIST_L)]
        a.rot(arm, k, 'lin')
        a.pos(arm, [(0, [0, 0, 0]), (1.3, [0, 0, 0]), (dust, [-1 * s, 0, -4.4], 'easeOutBack'), (dust + .8, [-1 * s, 0, -4.4]), (done, [0, 0, 0], 'easeOutQuad'), (4.5, [0, 0, 0])], 'lin')
        stretch(a, arm, [(0, 1), (1.3, 1), (dust, 1.45), (dust + .8, 1.45), (done, 1.15), (done + .35, 1), (4.5, 1)])
    torso = [(0, [10, 0, 0]), (.25, [5, 0, 0], 'easeInOutSine'), (look, [24, 0, -5], 'easeInOutSine'), (.85, [27, 0, 4], 'easeInOutSine'), (1.15, [25, 0, 5]), (1.4, [2, 0, 0], 'easeInOutSine')]
    torso += [(round(dust + .16 * i, 2), [6, 0, 3 if i % 2 else -3], 'easeInOutSine') for i in range(6)] + [(done, [-9, 0, 0], 'easeOutBack')]
    torso += [(round(done + .35 + .13 * i, 2), [-19 if i % 2 else -5, 0, 2 if i % 4 < 2 else -2], 'easeInOutSine') for i in range(9)] + [(4.5, [-6, 0, 0], 'easeInOutSine')]       # the laugh
    a.rot('torso', torso, 'lin')
    a.pos('root', [(0, [0, 0, 0]), (look, [0, -.4, 0], 'easeInOutSine'), (1.4, [0, 0, 0], 'easeInOutSine')] + [(round(done + .35 + .13 * i, 2), [0, 1.1 if i % 2 else 0, 0]) for i in range(9)] + [(4.5, [0, 0, 0])], 'lin')
    a.rot('leg_r', [(0, [0, 0, 5]), (look, [6, 0, 7], 'easeInOutSine'), (1.4, [0, 0, 6], 'easeInOutSine'), (4.5, [0, 0, 6])], 'lin')
    a.rot('leg_l', [(0, [0, 0, -5]), (look, [-5, 0, -7], 'easeInOutSine'), (1.4, [0, 0, -6], 'easeInOutSine'), (4.5, [0, 0, -6])], 'lin')
    a.scale('body', [(0, [1.04, .97, 1.04]), (.25, [.98, 1.03, .98], 'easeInOutSine'), (look, [1.04, .96, 1.04], 'easeInOutSine'), (1.4, [.98, 1.03, .98], 'easeInOutSine'), (done, [.96, 1.06, .96], 'easeOutBack')]
            + [(round(done + .35 + .13 * i, 2), [1.03, .98, 1.03] if i % 2 else [.98, 1.03, .98], 'easeInOutSine') for i in range(9)] + [(4.5, [1, 1, 1], 'easeInOutSine')], 'lin')
    for i in range(3):
        a.sound(round(dust + .16 * (2 * i) + .08, 2), 'dust')
    return a


def b_idle():
    """2.0 s loop. Drunk: swaying, loose arms, a hiccup."""
    a = angry(B('idle', 2.0, True))
    drunk_sway(a, 2.0, 5)
    a.rot('arm_r', [(0, [-10, 0, 14]), (1.0, [10, 0, 20]), (2.0, [-10, 0, 14])])
    a.rot('arm_l', [(0, [10, 0, -20]), (1.0, [-10, 0, -14]), (2.0, [10, 0, -20])])
    a.rot('torso', [(0, [6, 4, 0]), (1.0, [2, -4, 0]), (2.0, [6, 4, 0])])
    a.pos('root', [(0, [0, 0, 0]), (1.45, [0, 0, 0]), (1.55, [0, 1.2, 0]), (1.7, [0, 0, 0]), (2.0, [0, 0, 0])])
    a.scale('body', [(0, [1, 1, 1]), (1.45, [1, 1, 1]), (1.55, [0.95, 1.08, 0.95]), (1.7, [1, 1, 1]), (2.0, [1, 1, 1])])
    a.sound(1.5, 'hiccup')
    return fought(a, both=True, clear='', weapon=None)


def b_walk(name='walk', keys=False):
    """1.0 s loop. A drunk's march: wide, uneven, listing to one side."""
    a = angry(B(name, 1.0, True))
    a.rot('leg_r', [(0, [30, 0, 6]), (0.5, [-26, 0, 6]), (1.0, [30, 0, 6])])
    a.rot('leg_l', [(0, [-26, 0, -6]), (0.5, [30, 0, -6]), (1.0, [-26, 0, -6])])
    a.rot('arm_r', [(0, [-30, 0, 18]), (0.5, [24, 0, 30]), (1.0, [-30, 0, 18])])
    if keys:
        a.scale('keys', [(0, SHOWN)], 'lin')
        a.rot('arm_l', [(round(0.1 * i, 2), [-110, 10, -20 + (8 if i % 2 else -8)]) for i in range(11)], 'lin')
        for i in range(5):
            a.sound(round(0.1 + 0.2 * i, 2), 'keys')
    else:
        a.rot('arm_l', [(0, [24, 0, -30]), (0.5, [-30, 0, -18]), (1.0, [24, 0, -30])])
    a.pos('root', [(0, [0, 0, 0]), (0.25, [0, 1.4, 0]), (0.5, [0, 0, 0]), (0.75, [0, 1.0, 0]), (1.0, [0, 0, 0])])
    a.rot('root', [(0, [0, 6, -7]), (0.5, [0, -6, 4]), (1.0, [0, 6, -7])])
    a.scale('body', [(0, [1.05, 0.95, 1.05]), (0.25, [0.98, 1.03, 0.98]), (0.5, [1.05, 0.95, 1.05]),
                     (0.75, [0.98, 1.03, 0.98]), (1.0, [1.05, 0.95, 1.05])])
    return a


def b_walk_keys():
    return b_walk('walk_keys', True)


def b_run():
    """0.6 s loop. Charging, head down."""
    a = angry(B('run', 0.6, True))
    a.rot('leg_r', [(0, [40, 0, 0]), (0.3, [-40, 0, 0]), (0.6, [40, 0, 0])])
    a.rot('leg_l', [(0, [-40, 0, 0]), (0.3, [40, 0, 0]), (0.6, [-40, 0, 0])])
    a.rot('arm_r', [(0, [-60, 0, 20]), (0.3, [40, 0, 20]), (0.6, [-60, 0, 20])])
    a.rot('arm_l', [(0, [40, 0, -20]), (0.3, [-60, 0, -20]), (0.6, [40, 0, -20])])
    a.rot('torso', [(0, [18, 0, 0])], 'lin')
    a.pos('root', [(0, [0, 0, 0]), (0.15, [0, 2, 0]), (0.3, [0, 0, 0]), (0.45, [0, 2, 0]), (0.6, [0, 0, 0])])
    return fought(a, both=True, clear='', weapon=None)


def fought(a, *strikes, **how):
    """A blow: fight_acting.combat goes over it when it is written. strikes: when it lands (s). clear: which arms are kept out of him (an arm that goes across him says so itself: r_at)."""
    a.fought = (strikes, how)
    return a


def two(r, reach=1.0, l=None, lreach=None):
    """Both arms, the left one the mirror of the right."""
    return dict(r=r, rr=reach, l=l or [r[0], -r[1], -r[2]], lr=lreach or reach)


def legs(r, l=None, out=7):
    return dict(leg_r=[r, 0, out], leg_l=[-r if l is None else l, 0, -out])


# how he stands between two blows: low, his weight on the back foot, the spatula ready
GUARD_POSE = dict(hip=[0, 4, 0], at=[0, -.6, 0], torso=[5, 6, 0], r=[-46, 6, 40], rr=1.05, l=[-34, 10, -36], lr=1.0, leg_r=[-8, 0, 6], leg_l=[10, 0, -6], body=1.0, wrist=[-14, 0, 0], r_at=[0, 0, 0])


OVER_FROM = dict(hip=[-1, 8, 3], at=[.4, -.6, -.4], torso=[2, 12, 4], r=[-84, 32, 58], rr=1.15, l=[-36, 10, -48], lr=1.05, leg_r=[6, 0, 8], leg_l=[-6, 0, -6], body=1.0, wrist=[6, 0, 0])


HOME = dict(r_at=[0, 0, 0], l_at=[0, 0, 0])
# ...and with nothing in his hand, how a move of phase two starts and ends
REST = dict(GUARD_POSE, wrist=[0, 0, 0], **{k: v for k, v in HOME.items() if k not in GUARD_POSE})


def b_swipe():
    """1.4 s (BossState.SWIPE, 28 t). The spatula flurry: he sits back on his right leg with the spatula behind his shoulder, his left fist finding you, and lets it go across (hit
    0.5 s); it carries him round onto the other foot, coiled low; and back up the way it came (hit 1.0 s), onto his toes. His face never leaves you."""
    a = angry(B('swipe', 1.4, 'hold'))
    a.scale('big_spatula', [(0, SHOWN)], 'lin')
    fa.poses(a, [
        (0, None, GUARD_POSE),
        (.20, 'easeOutQuad', dict(hip=[-4, 9, 6], at=[.9, -.9, 1.4], torso=[-8, 17, 7], r=[-112, 44, 92], r_at=[-4.5, 1, 0], rr=1.2, l=[-88, 16, -14], lr=1.25, leg_r=[16, 0, 12], leg_l=[-20, 0, -4], body=1.05, wrist=[26, 0, 0])),
        (.41, 'easeInOutSine', dict(hip=[-6, 13, 9], at=[1.4, -1.6, 2.2], torso=[-11, 22, 10], r=[-118, 50, 102], r_at=[-5, 1, 0], rr=1.26, l=[-94, 18, -10], lr=1.34, leg_r=[20, 0, 14], leg_l=[-26, 0, -4], body=.94, wrist=[38, 0, 0])),
        (.50, 'strike', dict(hip=[7, -10, -5], at=[-.6, -.8, -3.2], torso=[14, -18, -6], r=[-84, -34, 0], r_at=[1, 0, -8], rr=1.62, l=[2, 0, -62], lr=1.1, leg_r=[-30, 0, 4], leg_l=[22, 0, -12], body=1.05, wrist=[-6, 0, 0])),
        (.60, 'easeOutQuad', dict(hip=[8, -17, -8], at=[-1.6, -1.6, -3.4], torso=[15, -27, -9], r=[-80, -72, 0], r_at=[3, 0, -9], rr=1.4, l=[38, 0, -70], lr=1.15, leg_r=[-34, 0, 2], leg_l=[28, 0, -14], body=.96, wrist=[-20, 0, 0])),
        (.88, 'easeInOutSine', dict(hip=[7, -19, -10], at=[-2.0, -2.8, -1.8], torso=[19, -26, -11], r=[-70, -76, 0], r_at=[3, .5, -9], rr=1.35, l=[46, 0, -56], lr=1.05, leg_r=[-26, 0, 2], leg_l=[32, 0, -16], body=.90, wrist=[-30, 0, 0])),
        (1.00, 'strike', dict(hip=[-3, 8, 7], at=[.8, 1.2, -3.4], torso=[-4, 18, 9], r=[-104, 34, 52], r_at=[-2.5, .6, -1], rr=1.64, l=[-26, 0, -78], lr=1.2, leg_r=[26, 0, 8], leg_l=[-26, 0, -6], body=1.12, wrist=[8, 0, 0])),
        (1.11, 'easeOutQuad', dict(hip=[-6, 14, 10], at=[1.4, 2.0, -2.6], torso=[-10, 25, 12], r=[-130, 48, 96], r_at=[-5, 1, 0], rr=1.35, l=[-42, 0, -86], lr=1.25, leg_r=[30, 0, 10], leg_l=[-32, 0, -4], body=1.08, wrist=[26, 0, 0])),
        (1.40, 'easeInOutSine', OVER_FROM),
    ])
    a.sound(0.16, 'grunt').sound(0.30, 'tell').sound(0.45, 'swing').sound(0.80, 'tell').sound(0.95, 'swing')
    return fought(a, .5, 1.0, clear='rl')


def b_swipe_overhead():
    """1.3 s (BossState.SWIPE_OVERHEAD, 26 t). The finisher of the flurry: out of the backhand both fists take the spatula up over his head and he goes up on his toes after it, bent
    back like a bow (he tracks you to 0.8 s); down it comes with all of him behind it (1.0 s), his feet off the ground; and he has to pull it out."""
    a = angry(B('swipe_overhead', 1.3, 'hold'))
    a.scale('big_spatula', [(0, SHOWN)], 'lin')
    fa.poses(a, [
        (0, None, OVER_FROM),
        (.16, 'easeInOutSine', dict(hip=[8, 6, 0], at=[0, -2.8, .6], torso=[12, 6, 0], r=[-66, 4, 14], rr=1.1, l=[-62, 0, -14], lr=1.15, leg_r=[-14, 0, 8], leg_l=[-14, 0, -8], body=.88, wrist=[-10, 0, 0])),
        (.42, 'easeOutBack', dict(hip=[-9, 0, 0], at=[0, 1.6, 1.0], torso=[-20, 0, 0], r=[-190, 0, 16], rr=1.34, l=[-188, 0, -20], lr=1.42, leg_r=[16, 0, 6], leg_l=[10, 0, -6], body=1.15, wrist=[22, 0, 0])),
        (.82, 'easeInOutSine', dict(hip=[-13, 0, 0], at=[0, 2.4, 1.6], torso=[-27, 0, 0], r=[-200, 0, 15], rr=1.42, l=[-197, 0, -19], lr=1.5, leg_r=[24, 0, 6], leg_l=[16, 0, -6], body=1.19, wrist=[40, 0, 0])),
        (1.00, 'strike', dict(hip=[20, 0, 0], at=[0, .4, -4.2], torso=[34, 0, 0], r=[-44, 0, 6], rr=1.62, l=[-44, 0, -10], lr=1.6, leg_r=[-34, 0, 8], leg_l=[-28, 0, -8], body=.80, wrist=[-10, 0, 0])),
        (1.08, 'easeOutQuad', dict(hip=[17, 0, 0], at=[0, -2.4, -3.6], torso=[36, 0, 0], r=[-40, 0, 8], rr=1.5, l=[-38, 0, -12], lr=1.45, leg_r=[-14, 0, 12], leg_l=[-14, 0, -12], body=.88, wrist=[-14, 0, 0])),
        (1.30, 'easeInOutSine', dict(hip=[9, 0, 0], at=[0, -1.6, -1.6], torso=[20, 4, 0], r=[-42, 6, 18], rr=1.2, l=[-34, 0, -24], lr=1.1, leg_r=[-6, 0, 8], leg_l=[-4, 0, -8], body=.98, wrist=[-10, 0, 0])),
    ])
    a.sound(0.14, 'grunt').sound(0.62, 'tell_heavy').sound(0.93, 'swing').sound(1.0, 'slam')
    return fought(a, 1.0, both=True)


def b_leap():
    """2.4 s, held (BossState.LEAP, AI-driven): he sinks into it with his fists dragged back (to 0.45 s), and goes (0.5 s: the entity jumps), long as a carrot; at the top he folds up,
    the spatula in both fists over his head, and hangs there looking down at you for as long as the server lets him. leap_dive is the way down."""
    a = angry(B('leap', 2.4, 'hold'))
    a.scale('big_spatula', [(0, SHOWN)], 'lin')
    fa.poses(a, [
        (0, None, dict(GUARD_POSE, **HOME)),
        (.20, 'easeOutQuad', dict(hip=[14, 0, 0], at=[0, -2.6, .4], torso=[10, 0, 0], body=.88, **two([34, 0, 30], 1.0), **legs(-30, -30, 9), wrist=[-20, 0, 0])),
        (.41, 'easeInOutSine', dict(hip=[22, 0, 0], at=[0, -4.6, .8], torso=[16, 0, 0], body=.76, **two([58, 0, 40], 1.05), **legs(-52, -52, 12), wrist=[-34, 0, 0])),
        (.50, 'strike', dict(hip=[-10, 0, 0], at=[0, 1.0, 0], torso=[-10, 0, 0], body=1.3, **two([-172, 0, 24], 1.4), **legs(30, 26, 4), wrist=[14, 0, 0])),
        (.72, 'easeOutQuad', dict(hip=[-14, 0, 0], at=[0, .6, 0], torso=[-14, 0, 0], body=1.18, **two([-186, 0, 26], 1.5), **legs(22, 8, 5), wrist=[24, 0, 0])),
        (1.05, 'easeInOutSine', dict(hip=[-6, 0, 0], at=[0, 0, 0], torso=[-16, 0, 0], body=1.0, **two([-198, 0, 20], 1.42), **legs(-66, -72, 8), wrist=[34, 0, 0])),
        (1.45, 'easeInOutSine', dict(hip=[4, 0, 0], at=[0, 1.4, 0], torso=[-22, 0, 0], body=.94, **two([-206, 0, 20], 1.5), **legs(-80, -84, 9), wrist=[44, 0, 0])),
        (2.40, 'easeInOutSine', dict(hip=[8, 0, 0], at=[0, 1.8, 0], torso=[-26, 0, 0], body=.92, **two([-210, 0, 20], 1.55), **legs(-86, -88, 10), wrist=[48, 0, 0])),
    ])
    a.sound(0.38, 'grunt').sound(0.5, 'jump')
    return fought(a, .5, 2.4, both=True)


def b_leap_dive():
    """0.9 s, held (the way down, as soon as he drops): over he goes, head first, the spatula ahead of him."""
    a = angry(B('leap_dive', 0.9, 'hold'))
    a.scale('big_spatula', [(0, SHOWN)], 'lin')
    fa.poses(a, [
        (0, None, dict(hip=[4, 0, 0], at=[0, 1.4, 0], torso=[-22, 0, 0], body=.94, **two([-206, 0, 20], 1.5), **legs(-80, -84, 9), wrist=[44, 0, 0], **HOME)),
        (.12, 'easeInCubic', dict(hip=[66, 0, 0], at=[0, 0, 0], torso=[14, 0, 0], body=1.2, **two([-150, 0, 34], 1.6), **legs(20, 26, 8), wrist=[-8, 0, 0])),
        (.90, 'easeOutQuad', dict(hip=[78, 0, 0], torso=[8, 0, 0], body=1.24, **two([-140, 0, 52], 1.6), **legs(14, 30, 10))),
    ])
    a.sound(0.0, 'whoosh').sound(0.05, 'roar_small')
    return fought(a, both=True, tremble=0)


def b_leap_land():
    """1.5 s (BossState.LEAP_LAND, 30 t). Flat on his belly (0.0 s), and he bounces, once; lies there with everything ringing while the waves go out; fists under him, up (1.1 s),
    and shakes his head clear."""
    a = angry(B('leap_land', 1.5, 'hold'))
    a.scale('big_spatula', [(0, SHOWN)], 'lin')
    flat, fl = [-90, 0, 96], 1.35
    fa.poses(a, [
        (0, None, dict(hip=[88, 0, 0], at=[0, 5.2, 9], torso=[0, 0, 0], body=[1.34, 1.05, .62], **two(flat, fl), **legs(24, 30, 14), wrist=[0, 0, 0], **HOME)),
        (.11, 'easeOutQuad', dict(hip=[82, 0, 3], at=[0, 12.0, 9], body=[.92, 1.03, 1.12], **two([-104, 0, 74], 1.2), **legs(-10, -4, 8), wrist=[24, 0, 0])),
        (.23, 'easeInQuad', dict(hip=[88, 0, 0], at=[0, 6.6, 9], body=[1.16, 1.02, .84], **two([-86, 0, 92], 1.25), **legs(14, 18, 12), wrist=[-6, 0, 0])),
        (.34, 'easeOutQuad', dict(at=[0, 7.8, 9], body=[1.0, 1.0, 1.0], **legs(8, 10, 10))),
        (.62, 'easeInOutSine', dict(hip=[86, 0, 0], at=[0, 7.8, 9], torso=[2, 0, 0], body=[1.03, 1.0, .97], **two([-96, 0, 78], 1.1), wrist=[0, 0, 0])),
        (.84, 'easeInOutSine', dict(hip=[58, 0, 0], at=[0, 6.0, 7], torso=[6, 0, 0], body=.92, **two([-60, 0, 26], 1.35), **legs(-20, -34, 9), wrist=[-24, 0, 0])),
        (1.10, 'easeInOutSine', dict(hip=[4, 0, 0], at=[0, -1.8, .4], torso=[12, 0, 0], body=.90, **two([-24, 0, 34], 1.0), **legs(-16, 10, 8), wrist=[-20, 0, 0])),
        (1.22, 'easeOutQuad', dict(hip=[-4, 9, 0], at=[0, .4, 0], torso=[-3, 13, 5], body=1.06, **legs(-6, 6, 7))),
        (1.32, 'easeInOutSine', dict(hip=[0, -7, 0], at=[0, 0, 0], torso=[2, -11, -4], body=1.0)),
        (1.50, 'easeInOutSine', dict(GUARD_POSE)),
    ])
    a.sound(0.0, 'slam').sound(0.23, 'thud').sound(0.8, 'grunt').sound(1.12, 'step')
    return fought(a, both=True, clear='')


def b_charge_windup():
    """0.7 s (BossState.CHARGE_WINDUP, 14 t; phase two goes at 9). Down goes his head like a bull's, a paw of the right foot throwing dirt behind him, another, both fists back: now."""
    a = angry(B('charge_windup', 0.7, 'hold'))
    fa.poses(a, [
        (0, None, dict(GUARD_POSE, wrist=[0, 0, 0], **HOME)),
        (.12, 'easeOutQuad', dict(hip=[8, 0, 0], at=[0, -1.8, 1.8], torso=[12, 0, 0], body=.90, **two([26, 0, 50], 1.1), leg_r=[-46, 0, 6], leg_l=[14, 0, -8])),
        (.26, 'easeInCubic', dict(hip=[11, 0, 0], at=[0, -2.2, 2.6], torso=[16, 0, 0], body=.86, **two([44, 0, 56], 1.2), leg_r=[44, 0, 8], leg_l=[10, 0, -8])),
        (.42, 'easeOutQuad', dict(hip=[12, 0, 0], at=[0, -2.4, 3.0], torso=[17, 0, 0], body=.84, **two([50, 0, 58], 1.25), leg_r=[-38, 0, 7], leg_l=[8, 0, -8])),
        (.55, 'easeInCubic', dict(hip=[13, 0, 0], at=[0, -2.8, 3.6], torso=[19, 0, 0], body=.82, **two([58, 0, 60], 1.3), leg_r=[42, 0, 9], leg_l=[-8, 0, -9])),
        (.70, 'easeInOutSine', dict(hip=[15, 0, 0], at=[0, -3.2, 4.4], torso=[22, 0, 0], body=.78, **two([66, 0, 62], 1.4), leg_r=[36, 0, 9], leg_l=[-24, 0, -9])),
    ])
    a.sound(0.02, 'tell_heavy').sound(0.2, 'step').sound(0.3, 'roar_small').sound(0.52, 'step')
    return fought(a, .75, both=True)


def b_charge():
    """0.4 s loop (BossState.CHARGE). Flat out behind his own forehead, both fists streaming, his feet a blur."""
    a = angry(B('charge', 0.4, True))
    a.rot('root', [(0, [14, 3, 3]), (.2, [16, -3, -3]), (.4, [14, 3, 3])])
    a.rot('torso', [(0, [16, -4, 0]), (.1, [20, 0, 0]), (.2, [16, 4, 0]), (.3, [20, 0, 0]), (.4, [16, -4, 0])])
    for arm, s, p in (('arm_r', 1, 0), ('arm_l', -1, 1)):
        a.rot(arm, [(0, [66 + 10 * p, 0, 56 * s]), (.1, [76, 0, 64 * s]), (.2, [66 + 10 * (1 - p), 0, 56 * s]), (.3, [76, 0, 64 * s]), (.4, [66 + 10 * p, 0, 56 * s])])
        stretch(a, arm, [(0, 1.3)])
    a.rot('leg_r', [(0, [72, 0, 4]), (.2, [-72, 0, 4]), (.4, [72, 0, 4])])
    a.rot('leg_l', [(0, [-72, 0, -4]), (.2, [72, 0, -4]), (.4, [-72, 0, -4])])
    a.pos('root', [(0, [0, -1.2, 0]), (.1, [0, 1.3, 0]), (.2, [0, -1.2, 0]), (.3, [0, 1.3, 0]), (.4, [0, -1.2, 0])])
    a.scale('body', [(0, [1.05, .92, 1.05]), (.1, [.95, 1.08, .95]), (.2, [1.05, .92, 1.05]), (.3, [.95, 1.08, .95]), (.4, [1.05, .92, 1.05])])
    a.sound(0.0, 'step').sound(0.2, 'step')
    return fought(a, both=True, clear='')


def b_stagger():
    """2.0 s (BossState.STAGGER, 40 t). Ran face first into something: knocked back on his heels,
    seeing stars, wobbling, shaking it off. Wide open."""
    a = B('stagger', 2.0, 'hold')
    a.rot('root', [(0, [-24, 0, 0]), (0.2, [-30, 0, 6], 'easeOutQuad'), (0.5, [-10, 0, -12]), (0.8, [6, 0, 12]),
                   (1.1, [-4, 0, -10]), (1.4, [4, 0, 8]), (1.7, [0, 0, -4]), (2.0, [0, 0, 0])])
    a.pos('root', [(0, [0, 0, 3]), (0.2, [0, -2, 4]), (0.6, [0, -1, 2]), (2.0, [0, 0, 0])])
    for arm, s in (('arm_r', 1), ('arm_l', -1)):
        a.rot(arm, [(0, [-40, 0, 60 * s]), (0.4, [-10, 0, 40 * s]), (0.9, [-40, 0, 70 * s]), (1.4, [-20, 0, 30 * s]),
                    (2.0, [-20, 0, 24 * s])])
    for leg, s in (('leg_r', 1), ('leg_l', -1)):
        a.rot(leg, [(0, [-20 * s, 0, 10 * s]), (0.5, [20 * s, 0, 6 * s]), (1.0, [-14 * s, 0, 8 * s]), (2.0, [0, 0, 0])])
    for brow, s in (('brow_r', 1), ('brow_l', -1)):
        a.pos(brow, [(0, [0, 1.2, 0]), (2.0, [0, 0.4, 0])])
        a.rot(brow, [(0, [0, 0, -12 * s]), (2.0, [0, 0, 6 * s])])
    a.scale('body', [(0, [1.15, 0.85, 1.15]), (0.3, [0.95, 1.05, 0.95]), (2.0, [1, 1, 1])], 'lin')
    a.sound(0.0, 'thud').sound(0.5, 'grunt')
    return fought(a, both=True, clear='')


def b_blink():
    """0.9 s loop (BossState.BLINK, a cycle per blink: 18 t, 9 in phase two at twice the speed). He draws himself in and is gone (0.33 s), and is there again already wound up, on his
    back foot (0.35 s: the teleport), coiling (that is your moment); a straight right with all of him behind it (0.75 s: the hit)."""
    a = angry(B('blink', 0.9, True))
    fa.poses(a, [
        (0, None, dict(hip=[2, 0, 0], at=[0, -.4, -1], torso=[8, -10, 0], r=[-60, -10, 20], rr=1.2, r_at=[0, 0, -3], l=[-30, 0, -50], lr=1.0, leg_r=[10, 0, 6], leg_l=[-10, 0, -6])),
        (.18, 'easeOutQuad', dict(hip=[8, 0, 0], at=[0, -2.6, 0], torso=[14, 0, 0], r=[-40, -20, 10], rr=1.0, r_at=[0, 0, -2], l=[-40, 20, -10], leg_r=[-12, 0, 5], leg_l=[-12, 0, -5])),
        (.36, 'step', dict(hip=[-6, 14, 6], at=[.8, 0, 2.6], torso=[-10, 22, 7], r=[34, 0, 58], rr=1.0, r_at=[-1, 0, 2], l=[-92, 18, -12], lr=1.4, leg_r=[22, 0, 10], leg_l=[-26, 0, -4])),
        (.64, 'easeOutQuad', dict(hip=[-9, 20, 8], at=[1, -.4, 3.4], torso=[-14, 30, 9], r=[50, 0, 68])),
        (.75, 'strike', dict(hip=[10, -12, -4], at=[-.4, .2, -4.2], torso=[16, -20, -5], r=[-92, -8, 4], rr=2.1, r_at=[0, 0, -6], l=[24, 0, -60], lr=1.0, leg_r=[-32, 0, 4], leg_l=[28, 0, -10])),
        (.82, 'easeOutQuad', dict(hip=[8, -10, -4], at=[-.4, -.4, -3.4], torso=[14, -18, -4], r=[-88, -12, 4], rr=1.8)),
        (.90, 'easeInOutSine', dict(hip=[2, 0, 0], at=[0, -.4, -1], torso=[8, -10, 0], r=[-60, -10, 20], rr=1.2, r_at=[0, 0, -3], l=[-30, 0, -50], lr=1.0, leg_r=[10, 0, 6], leg_l=[-10, 0, -6])),
    ], wrist=None)
    a.scale('root', [(0, [1, 1, 1]), (.12, [1, 1, 1]), (.21, [1.16, .82, 1.16], 'easeOutQuad'), (.33, [.12, 1.7, .12], 'easeInExpo'), (.349, [.02, 1.9, .02]), (.35, [.3, 1.6, .3]),
                     (.41, [1.12, .92, 1.12], 'easeOutBack'), (.48, [1, 1, 1]), (.9, [1, 1, 1])], 'lin')
    a.sound(0.32, 'whoosh').sound(0.40, 'tell').sound(0.72, 'swing')
    return fought(a, clear='rl', weapon=None)


def b_gatling():
    """3.5 s (BossState.GATLING, 70 t). Out comes the potato gatling (0.3 s), his left fist under the barrels, feet apart; it runs up, and he leans into two seconds of it (0.75 to
    2.75 s), shaken to pieces and loving it; then he tips it up and blows the smoke off (3.05 s)."""
    a = angry(B('gatling', 3.5, 'hold'))
    a.vis('potato_gun', False, [(0.3, True), (3.36, False)])
    aim = dict(hip=[8, 0, 0], at=[0, -2.0, 1.4], torso=[-2, 8, 0], r=[-92, -10, 10], rr=1.15, r_at=[0, 0, -3], l=[-88, 52, 0], lr=1.7, l_at=[-1, 0, -7], leg_r=[26, 0, 14], leg_l=[-30, 0, -12], body=.95)
    fa.poses(a, [
        (0, None, dict(GUARD_POSE, **HOME)),
        (.16, 'easeOutQuad', dict(hip=[2, 16, 0], torso=[10, 16, 0], r=[34, 0, 36], rr=1.0, l=[-50, 0, -30], leg_r=[14, 0, 9], leg_l=[-14, 0, -7])),
        (.36, 'easeOutBack', dict(hip=[-4, 4, 0], at=[0, .6, .6], torso=[-10, 4, 0], r=[-112, -6, 12], rr=1.2, r_at=[0, 0, -2], l=[-70, 30, -20], lr=1.4, l_at=[0, 0, -4], body=1.08)),
        (.66, 'easeInOutSine', aim),
        (2.76, None, dict(aim, hip=[12, 0, 0], at=[0, -2.4, 3.2])),
        (2.92, 'easeOutQuad', dict(hip=[0, 0, 0], at=[0, -.6, 1.6], torso=[-6, 0, 0], r=[-86, -14, 8], rr=1.0, l=[-20, 0, -40], lr=1.0, l_at=[0, 0, 0], leg_r=[8, 0, 9], leg_l=[-8, 0, -8], body=1.0)),
        (3.06, 'easeInOutSine', dict(torso=[6, -4, 0], r=[-128, -34, 4], rr=1.0, r_at=[1, 0, -5], body=1.05)),
        (3.18, 'easeOutQuad', dict(torso=[12, -6, 0], body=.95)),
        (3.50, 'easeInOutSine', dict(GUARD_POSE, **HOME)),
    ], wrist=None)
    # what it does to him: every round through his arms, his belly and his heels
    n = 41
    a.rot('gun_barrels', [(0, [0, 0, 0]), (0.45, [0, 0, 0]), (0.75, [0, 200, 0], 'easeInQuad')] + [(round(0.8 + 0.1 * i, 2), [0, 230 + 300 * (i + 1), 0]) for i in range(20)] + [(3.3, [0, 6860, 0], 'easeOutQuad')], 'lin')
    a.rot('potato_gun', [(0, [0, 0, 0])] + [(round(.75 + .05 * i, 2), [4 if i % 2 else -5, 0, 2 if i % 4 < 2 else -2]) for i in range(n)] + [(2.85, [0, 0, 0])], 'lin')
    a.rot('torso', [(round(.75 + .1 * i, 2), [-4 if i % 2 else 1, 8 + 5 * math.sin(i * .9), 2.5 if i % 2 else -2.5]) for i in range(20)], 'lin')
    a.scale('body', [(round(.75 + .05 * i, 2), [1.05, .93, 1.05] if i % 2 else [1.0, .98, 1.0]) for i in range(n)], 'lin')
    a.pos('root', [(round(.75 + .1 * i, 2), [.35 if i % 2 else -.35, -2.0, 1.4 + 1.8 * i / 20]) for i in range(20)], 'lin')
    a.sound(0.3, 'cloth').sound(0.42, 'tell').sound(0.6, 'keys').sound(3.1, 'puff')
    return fought(a, both=True, clear='')


def b_uppercut():
    """1.1 s (BossState.UPPERCUT, 22 t). He drops, the spatula trailing on the ground behind him (tracks you to 0.4 s), and comes up through you with it, off both feet (0.6 s)."""
    a = angry(B('uppercut', 1.1, 'hold'))
    a.scale('big_spatula', [(0, SHOWN)], 'lin')
    fa.poses(a, [
        (0, None, dict(GUARD_POSE)),
        (.20, 'easeOutQuad', dict(hip=[3, 11, 4], at=[1, -3.0, .8], torso=[6, 13, 8], body=.86, r=[24, 0, 44], rr=1.15, l=[-70, 14, -14], lr=1.2, leg_r=[-26, 0, 12], leg_l=[-34, 0, -8], wrist=[-10, 0, 0])),
        (.48, 'easeInOutSine', dict(hip=[5, 14, 6], at=[1.4, -4.4, 1.6], torso=[10, 17, 10], body=.76, r=[42, 0, 52], rr=1.25, l=[-78, 16, -10], lr=1.3, leg_r=[-40, 0, 14], leg_l=[-46, 0, -10], wrist=[-26, 0, 0])),
        (.60, 'strike', dict(hip=[-8, -6, -3], at=[0, 3.2, -2.6], torso=[-10, -10, -6], body=1.26, r=[-128, -6, 8], rr=1.7, r_at=[0, 0, -4], l=[30, 0, -58], lr=1.1, leg_r=[30, 0, 4], leg_l=[8, 0, -6], wrist=[-14, 0, 0])),
        (.70, 'easeOutQuad', dict(hip=[-16, -10, -4], at=[0, 5.0, -2.0], torso=[-20, -14, -8], body=1.18, r=[-196, 0, 12], rr=1.5, r_at=[0, 0, 0], l=[44, 0, -66], leg_r=[40, 0, 5], leg_l=[-20, 0, -6], wrist=[26, 0, 0])),
        (.86, 'easeInQuad', dict(hip=[-2, -4, 0], at=[0, -1.6, -.6], torso=[6, -4, 0], body=.88, r=[-150, 0, 34], rr=1.2, l=[-10, 0, -54], leg_r=[-14, 0, 9], leg_l=[-14, 0, -9], wrist=[-16, 0, 0])),
        (1.10, 'easeInOutSine', dict(GUARD_POSE)),
    ])
    a.sound(0.18, 'grunt').sound(0.38, 'tell').sound(0.55, 'swing').sound(0.88, 'step')
    return fought(a, .6)


def b_air_spike():
    """1.5 s, held (BossState.AIR_SPIKE). Straight up after you, the spatula coming over (0.0 s); level with you he folds in the middle and swats you back down (0.45 s); and drops
    after it (the landing is leap_land)."""
    a = angry(B('air_spike', 1.5, 'hold'))
    a.scale('big_spatula', [(0, SHOWN)], 'lin')
    fa.poses(a, [
        (0, None, dict(hip=[-12, -6, -3], at=[0, 0, 0], torso=[-14, -8, -5], body=1.24, r=[-180, 0, 14], rr=1.45, l=[34, 0, -60], lr=1.1, leg_r=[34, 0, 5], leg_l=[14, 0, -6], wrist=[20, 0, 0], **HOME)),
        (.20, 'easeInOutSine', dict(hip=[-16, 0, 0], torso=[-26, 0, 0], body=1.06, **two([-204, 0, 16], 1.5), **legs(-30, -50, 7), wrist=[38, 0, 0])),
        (.35, 'easeInOutSine', dict(hip=[-20, 0, 0], torso=[-32, 0, 0], body=1.0, **two([-214, 0, 16], 1.55), **legs(-50, -66, 8), wrist=[50, 0, 0])),
        (.45, 'strike', dict(hip=[30, 0, 0], torso=[36, 0, 0], body=.82, **two([-46, 0, 8], 1.8), **legs(-58, -46, 9), wrist=[-10, 0, 0])),
        (.56, 'easeOutQuad', dict(hip=[42, 0, 0], torso=[34, 0, 0], body=.90, **two([-18, 0, 14], 1.5), **legs(-20, -10, 9), wrist=[-22, 0, 0])),
        (.90, 'easeInOutSine', dict(hip=[58, 0, 0], torso=[14, 0, 0], body=1.12, **two([-150, 0, 60], 1.4), **legs(24, 34, 10), wrist=[10, 0, 0])),
        (1.50, 'easeOutQuad', dict(hip=[74, 0, 0], torso=[8, 0, 0], body=1.2, **two([-146, 0, 70], 1.4), **legs(14, 26, 11))),
    ])
    a.sound(0.0, 'jump').sound(0.22, 'tell_heavy').sound(0.41, 'swing').sound(0.45, 'roar_small')
    return fought(a, .45, both=True, clear='')


def b_slam():
    """2.5 s. Crouch, jump (0.6 s), tuck, belly-flop on the target (1.5 s), push himself back up."""
    a = angry(B('slam', 2.5, 'hold'))
    a.pos('root', [(0, [0, 0, 0]), (0.5, [0, -4, 0], 'easeInOutSine'), (0.6, [0, 0, 0], 'easeOutQuad'),
                   (1.5, [0, 0, 0]), (1.55, [0, -6, 0], 'easeOutQuad'), (2.1, [0, -6, 0]), (2.5, [0, 0, 0], 'easeInOutSine')], 'lin')
    a.rot('root', [(0, [0, 0, 0]), (0.5, [20, 0, 0]), (0.6, [-10, 0, 0], 'easeOutQuad'), (1.1, [-20, 0, 0]),
                   (1.45, [70, 0, 0], 'easeInQuad'), (1.55, [88, 0, 0]), (2.1, [86, 0, 0]), (2.5, [0, 0, 0], 'easeInOutSine')], 'lin')
    for arm, s in (('arm_r', 1), ('arm_l', -1)):
        a.rot(arm, [(0, [-20, 0, 24 * s]), (0.5, [40, 0, 20 * s]), (0.6, [-170, 0, 20 * s], 'easeOutQuad'),
                    (1.2, [-160, 0, 30 * s]), (1.5, [-90, 0, 90 * s], 'easeInQuad'), (2.1, [-90, 0, 80 * s]),
                    (2.3, [-150, 0, 10 * s]), (2.5, [-20, 0, 24 * s], 'easeInOutSine')], 'lin')
    for leg in ('leg_r', 'leg_l'):
        a.rot(leg, [(0, [0, 0, 0]), (0.5, [-50, 0, 0]), (0.6, [30, 0, 0]), (1.1, [-60, 0, 0]), (1.5, [10, 0, 0]),
                    (2.2, [10, 0, 0]), (2.5, [0, 0, 0])])
    a.scale('body', [(0, [1, 1, 1]), (0.5, [1.15, 0.85, 1.15]), (0.6, [0.88, 1.2, 0.88], 'easeOutQuad'),
                     (1.45, [0.95, 1.08, 0.95]), (1.55, [1.3, 0.75, 1.3], 'easeOutQuad'), (1.8, [1.05, 0.95, 1.05]),
                     (2.5, [1, 1, 1])], 'lin')
    a.sound(0.6, 'jump').sound(1.5, 'slam').sound(1.52, 'roar_small').sound(2.2, 'grunt')
    return a


def b_breath():
    """3.0 s (BossState.BREATH). A pull at the bottle until his cheeks are round (to 0.5 s), tossed over his shoulder, the lighter up under his chin; his whole belly goes into it
    (0.8 to 2.6 s), getting smaller as it empties; and a burp with the last of it (2.72 s)."""
    a = angry(B('breath', 3.0, 'hold'))
    a.vis('bottle', True, [(0.58, False)])
    a.scale('bottle_liquid', [(0, [1, 0.5, 1]), (.15, [1, 0.5, 1]), (.48, [1, 0, 1])], 'lin')
    a.rot('bottle', [(0, [0, 0, 0]), (0.15, BOTTLE_UP, 'easeOutQuad'), (0.46, BOTTLE_UP), (0.6, [0, 0, 0])], 'lin')
    a.scale('lighter', [(0, SHOWN)], 'lin')
    spit = dict(hip=[7, 0, 0], at=[0, -1.8, -1.0], torso=[11, 0, 0], r=[44, 0, 54], rr=1.2, l=[-96, 24, 0], lr=1.55, l_at=[-1, -5, -6], leg_r=[24, 0, 12], leg_l=[-28, 0, -10])
    fa.poses(a, [
        (0, None, dict(GUARD_POSE, **HOME)),
        (.15, 'easeOutQuad', dict(hip=[-6, 0, 0], at=[0, 0, .8], torso=[-16, 0, 0], r=DRINK_R, rr=1.6, l=[-10, 0, -34], leg_r=[8, 0, 8], leg_l=[-8, 0, -8])),
        (.46, 'easeInOutSine', dict(hip=[-9, 0, 0], at=[0, .4, 1.2], torso=[-22, 0, 0], r=[DRINK_R[0] - 8, DRINK_R[1], 0], rr=1.65, l=[-30, 10, -30], lr=1.1)),
        (.60, 'easeOutQuad', dict(hip=[-12, 6, 0], at=[0, .8, 2.0], torso=[-24, 8, 0], r=[-160, 0, 90], rr=1.4, l=[-58, 44, 0], lr=1.45, l_at=[-2, -1, -7])),
        (.72, 'easeInOutSine', dict(hip=[-14, 0, 0], at=[0, .9, 2.4], torso=[-26, 0, 0], r=[20, 0, 60], rr=1.1)),
        (.80, 'strike', spit),
        (2.55, None, dict(spit, hip=[9, 0, 0], at=[0, -2.8, -2.2], torso=[18, 0, 0], r=[58, 0, 50], l=[-104, 24, 0])),
        (2.68, 'easeInOutSine', dict(hip=[4, 0, 0], at=[0, -1.4, 0], torso=[2, 0, 0], r=[10, 0, 34], rr=1.0, l=[-30, 0, -34], lr=1.0, l_at=[0, 0, 0], leg_r=[4, 0, 8], leg_l=[-4, 0, -8])),
        (2.76, 'easeOutBack', dict(hip=[-4, 0, 0], at=[0, 1.0, .4], torso=[-12, 0, 0])),
        (3.00, 'easeInOutSine', dict(GUARD_POSE)),
    ], wrist=None)
    a.scale('body', [(0, [1, 1, 1]), (.2, [1.05, 1.0, 1.05]), (.46, [1.17, 1.03, 1.17], 'easeInOutSine'), (.72, [1.24, 1.05, 1.24], 'easeOutBack'), (.80, [.96, 1.0, .96], 'easeInCubic')]
            + [(round(.9 + .1 * i, 2), [(1.01 if i % 2 else .96) - .006 * i, (.98 if i % 2 else 1.03) - .008 * i, (1.01 if i % 2 else .96) - .006 * i]) for i in range(17)]
            + [(2.68, [1.06, .90, 1.06]), (2.76, [.95, 1.10, .95], 'easeOutQuad'), (3.0, [1, 1, 1], 'easeInOutSine')], 'lin')
    a.sound(0.18, 'glug').sound(0.32, 'glug').sound(0.58, 'tell_heavy').sound(0.7, 'flick').sound(0.8, 'whoosh').sound(1.2, 'flame').sound(1.8, 'flame').sound(2.4, 'flame').sound(2.74, 'burp')
    return fought(a, both=True, clear='')


def b_throw():
    """2.0 s (BossState.THROW). The rag over the lighter (lit at 0.5 s), a look at it, a look at you; right back on his heel with it (0.95 s), and he throws himself after it (1.1 s), one
    leg up behind him."""
    a = angry(B('throw', 2.0, 'hold'))
    a.vis('molotov', True, [(1.12, False)])
    a.vis('lighter', False, [(0.2, True), (0.72, False)])
    a.scale('molotov_flame', [(0, HIDDEN), (.48, HIDDEN), (.5, [1.5, 1.5, 1.5])] + [(round(.56 + .06 * i, 2), [1.12, .9, 1.12] if i % 2 else [.9, 1.12, .9]) for i in range(10)], 'lin')
    fa.poses(a, [
        (0, None, dict(GUARD_POSE, **HOME)),
        (.30, 'easeOutQuad', dict(hip=[2, 0, 0], at=[0, -1.0, 0], torso=[12, 0, 0], body=.97, r=[-82, -34, 0], rr=1.35, r_at=[0, 0, -5], l=[-76, 38, 0], lr=1.4, l_at=[0, -1, -6], leg_r=[-6, 0, 8], leg_l=[6, 0, -8])),
        (.52, 'easeInOutSine', dict(torso=[16, 0, 0], l=[-82, 44, 0], body=.95)),
        (.64, 'easeOutBack', dict(hip=[-4, 6, 0], at=[0, .3, .6], torso=[-8, 6, 4], body=1.06, r=[-104, -10, 14], rr=1.4, r_at=[0, 0, -2], l=[-20, 0, -44], lr=1.0, l_at=[0, 0, 0])),
        (.80, 'easeInOutSine', dict(hip=[-8, 13, 7], at=[1.2, -.8, 2.2], torso=[-12, 20, 9], body=1.0, r=[-168, 30, 66], rr=1.15, r_at=[-2, 1, 1], l=[-96, 20, -8], lr=1.4, leg_r=[20, 0, 12], leg_l=[-32, 0, -4])),
        (.98, 'easeInOutSine', dict(hip=[-11, 17, 9], at=[1.6, -1.4, 3.0], torso=[-16, 25, 11], body=.94, r=[-186, 34, 76], rr=1.2, l=[-100, 22, -6], lr=1.48, leg_r=[24, 0, 14], leg_l=[-40, 0, -4])),
        (1.10, 'strike', dict(hip=[12, -12, -5], at=[-.6, .6, -4.0], torso=[20, -18, -6], body=1.12, r=[-74, -18, 6], rr=1.7, r_at=[0, 0, -5], l=[30, 0, -56], lr=1.1, leg_r=[-10, 0, 4], leg_l=[20, 0, -8])),
        (1.24, 'easeOutQuad', dict(hip=[22, -18, -7], at=[-1.0, -.6, -4.6], torso=[24, -24, -8], body=.92, r=[-24, -34, 4], rr=1.3, l=[48, 0, -70], leg_r=[62, 0, 6], leg_l=[-14, 0, -10])),
        (1.55, 'easeInOutSine', dict(hip=[8, -6, -2], at=[-.4, -1.2, -1.6], torso=[10, -8, -2], body=1.0, r=[-20, 0, 26], rr=1.0, r_at=[0, 0, 0], l=[0, 0, -40], lr=1.0, leg_r=[10, 0, 7], leg_l=[-6, 0, -7])),
        (2.00, 'easeInOutSine', dict(GUARD_POSE)),
    ], wrist=None)
    a.sound(0.4, 'flick').sound(0.5, 'flame').sound(0.78, 'tell').sound(1.06, 'swing').sound(1.3, 'step')
    return fought(a, 1.1, clear='')


def b_drink_handle():
    """2.5 s. THE WARNING: next to his van, the 1.75 l handle comes out and goes down in one, the
    level sinking for all to see (0.5-2.1 s). Then he throws it over his shoulder."""
    a = angry(B('drink_handle', 2.5, 'hold'))
    a.vis('handle', False, [(0.1, True), (2.3, False)])
    a.rot('arm_r', [(0, [-20, 0, 24]), (0.1, [10, 0, 20]), (0.5, DRINK_R, 'easeInOutSine'), (2.1, DRINK_R),
                    (2.25, [-190, 0, 20], 'easeInOutSine'), (2.35, [-200, 0, 20]), (2.5, [-20, 0, 24], 'easeInOutSine')], 'lin')
    stretch(a, 'arm_r', [(0, 1), (0.1, 1), (0.5, 1.6, 'easeInOutSine'), (2.1, 1.6), (2.3, 1.2), (2.5, 1)])
    a.rot('handle', [(0, [0, 0, 0]), (0.2, [0, 0, 0]), (0.5, BOTTLE_UP, 'easeInOutSine'), (2.1, BOTTLE_UP), (2.3, [0, 0, 0])])
    chug(a, 'handle', 0.5, 2.1, 6)
    a.rot('torso', [(0, [0, 0, 0]), (0.5, [-36, 0, 0], 'easeInOutSine'), (2.1, [-40, 0, 0]), (2.3, [-10, 0, 0]),
                    (2.5, [0, 0, 0])], 'lin')
    a.rot('arm_l', [(0, [-20, 0, -24]), (0.6, [-30, 0, -100]), (1.0, [-20, 0, -80]), (1.4, [-30, 0, -100]),
                    (1.8, [-20, 0, -80]), (2.5, [-20, 0, -24])])
    a.scale('body', [(0, [1, 1, 1]), (0.5, [1, 1, 1])]
            + [(round(0.5 + 0.267 * i + 0.13, 3), [1.04 + 0.01 * i, 1.0, 1.04 + 0.01 * i]) for i in range(6)]
            + [(2.2, [1.12, 1.0, 1.12]), (2.5, [1.04, 1.02, 1.04])], 'cat')
    a.scale('blush', [(0, [0, 0, 0]), (0.5, [0, 0, 0]), (2.1, [1.1, 2.4, 1]), (2.5, [1.1, 2.0, 1])])
    a.sound(0.15, 'cloth').sound(2.3, 'whoosh')
    return a


def b_enter_car():
    """0.8 s. Hauls himself in behind the wheel (he is already seated: this is the settle)."""
    a = angry(B('enter_car', 0.8, 'hold'))
    seated(a)
    a.pos('root', [(0, [0, 3, 2]), (0.4, [0, -1, 0], 'easeInQuad'), (0.8, [0, 0, 0], 'easeOutBack')], 'lin')
    a.scale('blush', [(0, [1.1, 2.0, 1]), (0.8, [0, 0, 0])], 'lin')
    a.sound(0.4, 'thud')
    return a


def seated(a):
    for leg in ('leg_r', 'leg_l'):
        a.rot(leg, [(0, [-85, 0, 0])], 'lin')
    a.pos('root', [(0, [0, 0, 0])], 'lin')
    return a


def b_drive():
    """1.0 s loop. Both stubs on the wheel, leaning into it, bouncing on the seat."""
    a = angry(seated(B('drive', 1.0, True)))
    for arm, s in (('arm_r', 1), ('arm_l', -1)):
        a.rot(arm, [(0, [-80, -20 * s, 0]), (0.25, [-84, -18 * s, 4]), (0.5, [-80, -20 * s, 0]), (0.75, [-84, -22 * s, -4]),
                    (1.0, [-80, -20 * s, 0])])
        stretch(a, arm, [(0, 1.3)])
    a.rot('torso', [(0, [14, 0, -2]), (0.5, [16, 0, 2]), (1.0, [14, 0, -2])])
    a.pos('torso', [(0, [0, 0, 0]), (0.25, [0, 0.6, 0]), (0.5, [0, 0, 0]), (0.75, [0, 0.6, 0]), (1.0, [0, 0, 0])])
    return a


def b_exit_stumble():
    """4.0 s. Falls out of the van plastered: staggers, windmills, nearly goes down, spins, hiccups,
    rubs his head, finds his feet. Wide open the whole time."""
    a = B('exit_stumble', 4.0, 'hold')
    a.rot('root', [(0, [0, 0, 0]), (0.4, [14, 0, 18]), (0.8, [-6, 30, -20]), (1.2, [20, 60, 14]), (1.6, [30, 80, -6]),
                   (1.9, [8, 160, -22]), (2.3, [-4, 260, 10]), (2.7, [6, 360, -8]), (3.2, [0, 360, 6]), (3.6, [0, 360, -3]),
                   (3.6 + EPS, [0, 0, -3], 'lin'), (4.0, [0, 0, 0])])
    a.pos('root', [(0, [0, 0, 0]), (1.4, [0, 0, 0]), (1.6, [0, -3, 0]), (1.9, [0, 0, 0]), (4.0, [0, 0, 0])])
    for arm, s in (('arm_r', 1), ('arm_l', -1)):
        a.rot(arm, [(round(0.2 * i, 2), [(-160 if (i + (s > 0)) % 2 else 20), 0, 60 * s]) for i in range(10)]
              + [(2.6, [-20, 0, 30 * s]), (4.0, [-20, 0, 24 * s])])
    a.rot('arm_r', [(2.6, [-20, 0, 30]), (2.9, [-176, -24, 10], 'easeInOutSine'), (3.1, [-168, -24, 10]),
                    (3.3, [-176, -24, 10]), (3.6, [-20, 0, 24], 'easeInOutSine'), (4.0, [-20, 0, 24])], 'lin')
    stretch(a, 'arm_r', [(0, 1), (2.6, 1), (2.9, 2.0), (3.3, 2.0), (3.6, 1)])
    for leg, s in (('leg_r', 1), ('leg_l', -1)):
        a.rot(leg, [(round(0.25 * i, 2), [30 * s if i % 2 else -30 * s, 0, 8 * s]) for i in range(11)] + [(4.0, [0, 0, 0])])
    for brow, s in (('brow_r', 1), ('brow_l', -1)):
        a.pos(brow, [(0, [0, 1.2, 0]), (1.0, [0, -0.6, 0]), (2.0, [0, 1.0, 0]), (4.0, [0, -0.8, 0])])
        a.rot(brow, [(0, [0, 0, -10 * s]), (2.0, [0, 0, 14 * s]), (4.0, [0, 0, 18 * s])])
    a.sound(0.2, 'thud').sound(1.0, 'hiccup').sound(1.6, 'grunt').sound(2.4, 'hiccup').sound(3.0, 'pat')
    return a


def b_phase():
    """3.0 s. Half his health gone: drops to one knee, punches the ground twice, rises and roars."""
    a = angry(B('phase', 3.0, 'hold'))
    a.pos('root', [(0, [0, 0, 0]), (0.3, [0, -5, 0], 'easeOutQuad'), (1.0, [0, -5, 0]), (1.5, [0, 0, 0], 'easeInOutSine'),
                   (3.0, [0, 0, 0])], 'lin')
    a.rot('leg_r', [(0, [0, 0, 0]), (0.3, [-80, 0, 0]), (1.0, [-80, 0, 0]), (1.5, [0, 0, 0])])
    a.rot('leg_l', [(0, [0, 0, 0]), (0.3, [40, 0, 0]), (1.0, [40, 0, 0]), (1.5, [0, 0, 0])])
    a.rot('arm_r', [(0, [-20, 0, 24]), (0.3, [-150, 0, 20]), (0.45, [-20, 0, 10], 'easeInExpo'), (0.6, [-150, 0, 20]),
                    (0.75, [-20, 0, 10], 'easeInExpo'), (1.2, [-60, 0, 110], 'easeOutExpo'), (2.4, [-60, 0, 110]),
                    (3.0, [-20, 0, 24])], 'lin')
    a.rot('arm_l', [(0, [-20, 0, -24]), (1.0, [-20, 0, -24]), (1.2, [-60, 0, -110], 'easeOutExpo'), (2.4, [-60, 0, -110]),
                    (3.0, [-20, 0, -24])], 'lin')
    a.rot('torso', [(0, [0, 0, 0]), (0.3, [30, 0, 0]), (1.0, [30, 0, 0]), (1.2, [-24, 0, 0], 'easeOutExpo'), (2.4, [-24, 0, 0]),
                    (3.0, [0, 0, 0])], 'lin')
    a.scale('body', [(0, [1, 1, 1]), (1.0, [1, 1, 1]), (1.2, [0.88, 1.24, 0.88], 'easeOutExpo')]
            + [(round(1.3 + 0.08 * i, 2), [0.9, 1.2, 0.9] if i % 2 else [0.86, 1.25, 0.86]) for i in range(14)]
            + [(3.0, [1, 1, 1])], 'lin')
    a.sound(0.45, 'slam').sound(0.75, 'slam').sound(1.2, 'roar')
    return a


def b_death():
    """5.0 s. Staggers, sinks to his knees, both hands on his bald head, sobs, topples backwards."""
    a = B('death', 5.0, 'hold')
    a.pos('root', [(0, [0, 0, 0]), (0.8, [0, 0, 2]), (1.0, [0, 0, 2]), (1.5, [0, -5, 2], 'easeInQuad'), (3.8, [0, -5, 2]),
                   (4.4, [0, -7, 10], 'easeInQuad'), (5.0, [0, -7, 10])], 'lin')
    a.rot('root', [(0, [0, 0, 0]), (0.4, [-8, 0, 10]), (0.8, [-4, 0, -8]), (1.5, [10, 0, 0]), (3.8, [10, 0, 0]),
                   (4.4, [-90, 0, 0], 'easeInQuad'), (4.55, [-84, 0, 0]), (4.7, [-90, 0, 0]), (5.0, [-90, 0, 0])], 'lin')
    for leg in ('leg_r', 'leg_l'):
        a.rot(leg, [(0, [0, 0, 0]), (1.0, [0, 0, 0]), (1.5, [-90, 0, 0]), (3.8, [-90, 0, 0]), (4.4, [-20, 0, 0])])
    for arm, s, on in (('arm_r', 1, [-166, -20, 4]), ('arm_l', -1, [-166, 20, -4])):
        a.rot(arm, [(0, [-20, 0, 24 * s]), (1.5, [-20, 0, 24 * s]), (2.0, on, 'easeInOutSine')]
              + [(round(2.1 + 0.12 * i, 2), [on[0] + (3 if i % 2 else -3), on[1], on[2]]) for i in range(14)]
              + [(4.4, [-140, 0, 70 * s], 'easeInQuad'), (5.0, [-140, 0, 70 * s])], 'lin')
        stretch(a, arm, [(0, 1), (1.5, 1), (2.0, 1.8), (3.8, 1.8), (4.4, 1)])
    a.vis('tears', False, [(2.2, True)])
    a.scale('body', [(0, [1, 1, 1]), (2.2, [1, 1, 1])]
            + [(round(2.3 + 0.15 * i, 2), [1.03, 0.97, 1.03] if i % 2 else [1, 1, 1]) for i in range(10)]
            + [(4.4, [1.15, 0.85, 1.15], 'easeOutQuad'), (5.0, [1, 1, 1])], 'lin')
    for brow, s in (('brow_r', 1), ('brow_l', -1)):
        a.pos(brow, [(0, [0, -0.8, 0]), (1.5, [0, 1.5, 0]), (5.0, [0, 1.5, 0])])
        a.rot(brow, [(0, [0, 0, 18 * s]), (1.5, [0, 0, -20 * s]), (5.0, [0, 0, -20 * s])])
    a.sound(0.4, 'grunt').sound(1.5, 'thud').sound(2.3, 'sob').sound(3.0, 'sob').sound(4.4, 'slam')
    return a


# ===================================================================== phase one, more combos

def b_dash_combo():
    """2.75 s (BossState.DASH_COMBO, 55 t; phase two comes in at 5). He coils; the Taco Tornado: three dashes, low, the spatula streaming behind him, and a swing out of the end of each (0.65 forehand, 1.15 backhand, 1.65 a
    chop from over his head); then he winds himself up and goes round twice with it held out (the hit at 2.15 s), and has to find his feet."""
    a = angry(B('dash_combo', 2.75, 'hold'))
    a.scale('big_spatula', [(0, SHOWN)], 'lin')
    run = lambda s: dict(leg_r=[52 * s, 0, 5], leg_l=[-52 * s, 0, -5])
    fa.poses(a, [
        (0, None, GUARD_POSE),
        (0.41, 'easeOutQuad', dict(hip=[9, 10, 5], at=[.6, -2.2, 1.4], torso=[6, 15, 7], body=.88, r=[-64, 40, 86], rr=1.2, l=[-88, 14, -12], lr=1.2, wrist=[20, 0, 0], **run(-1))),
        (0.56, 'easeInOutSine', dict(hip=[14, 12, 6], at=[.6, -1.4, 0], torso=[8, 18, 8], body=1.06, r=[-84, 50, 96], rr=1.25, l=[-60, 0, -40], wrist=[34, 0, 0], **run(1))),
        (0.65, 'strike', dict(hip=[12, -10, -5], at=[-.6, -1.0, -3.0], torso=[14, -18, -6], body=1.04, r=[-86, -36, 0], rr=1.6, r_at=[1, 0, -8], l=[20, 0, -62], lr=1.1, leg_r=[-32, 0, 4], leg_l=[26, 0, -12], wrist=[-8, 0, 0])),
        (0.75, 'easeOutQuad', dict(hip=[10, -17, -8], at=[-1.4, -2.0, -2.0], torso=[16, -26, -9], body=.90, r=[-76, -74, 0], rr=1.35, r_at=[3, 0, -9], l=[40, 0, -66], wrist=[-24, 0, 0], **run(-.6))),
        (1.03, 'easeInOutSine', dict(hip=[22, -17, -8], at=[-1.0, -1.8, -.6], torso=[18, -26, -9], body=1.05, r=[-70, -78, 0], rr=1.35, l=[52, 0, -50], wrist=[-32, 0, 0], **run(1))),
        (1.15, 'strike', dict(hip=[2, 9, 6], at=[.8, .6, -3.0], torso=[0, 18, 8], body=1.12, r=[-98, 36, 50], rr=1.62, r_at=[0, 0, -2], l=[-24, 0, -78], lr=1.2, leg_r=[26, 0, 8], leg_l=[-28, 0, -6], wrist=[8, 0, 0])),
        (1.25, 'easeOutQuad', dict(hip=[-4, 13, 8], at=[1.2, 1.2, -1.6], torso=[-8, 22, 10], body=1.08, r=[-150, 40, 66], rr=1.35, r_at=[-2, 1, 0], l=[-60, 0, -60], wrist=[30, 0, 0])),
        (1.49, 'easeInOutSine', dict(hip=[-4, 4, 2], at=[.2, 3.0, .4], torso=[-20, 4, 0], body=1.14, **two([-198, 0, 18], 1.42), wrist=[42, 0, 0], leg_r=[-34, 0, 6], leg_l=[24, 0, -6])),
        (1.65, 'strike', dict(hip=[20, 0, 0], at=[0, -.6, -4.0], torso=[32, 0, 0], body=.80, **two([-46, 0, 10], 1.6), wrist=[-10, 0, 0], leg_r=[-30, 0, 9], leg_l=[-24, 0, -9])),
        (1.75, 'easeOutQuad', dict(hip=[14, 0, 0], at=[0, -2.8, -3.0], torso=[30, 0, 0], body=.88, **two([-42, 0, 14], 1.4), wrist=[-14, 0, 0])),
        (1.93, 'easeInOutSine', dict(hip=[6, 44, 0], at=[0, -2.2, -.6], torso=[8, 24, 0], body=.90, r=[-84, 60, 90], rr=1.3, r_at=[-1, 0, 0], l=[-84, -30, -70], lr=1.2, leg_r=[-16, 0, 12], leg_l=[-16, 0, -12], wrist=[20, 0, 0])),
        (2.05, 'easeInQuad', dict(torso=[4, 0, 6], at=[0, 1.0, 0], body=1.08, r=[-90, 20, 92], rr=1.7, l=[-90, -20, -92], lr=1.5, leg_r=[10, 0, 20], leg_l=[10, 0, -20], wrist=[4, 0, 0])),
        (2.45, None, dict(torso=[2, 0, 9], at=[0, .8, 0], body=1.05, r=[-90, 16, 90], rr=1.6, l=[-90, -16, -90], lr=1.4)),
        (2.57, 'easeOutQuad', dict(torso=[6, -8, -8], at=[1.2, -1.0, 0], body=.95, r=[-60, -10, 60], rr=1.2, l=[-40, 0, -70], lr=1.1, leg_r=[-12, 0, 12], leg_l=[18, 0, -10])),
        (2.75, 'easeInOutSine', dict(GUARD_POSE)),
    ])
    turn_ = a.bones['root']['rotation']
    for k in [k for k in turn_ if float(k) > 1.93]:
        turn_.pop(k)
    a.rot('root', [(2.05, [3, -40, 0], 'easeInQuad'), (2.45, [3, -640, 0]), (2.57, [2, -724, -6], 'easeOutQuad'), (2.571, [2, -4, -6]), (2.75, GUARD_POSE['hip'], 'easeInOutSine')], 'lin')
    for t in (0.43, 0.93):
        a.sound(t, 'whoosh')
    a.sound(0.49, 'tell').sound(0.61, 'swing').sound(0.97, 'tell').sound(1.11, 'swing').sound(1.39, 'tell_heavy').sound(1.6, 'swing').sound(1.87, 'roar_small').sound(2.07, 'swing').sound(2.27, 'swing').sound(2.55, 'step')
    return fought(a, .65, 1.15, 1.65, 2.15, clear='l')


def b_van_kick():
    """1.2 s (BossState.VAN_KICK, 24 t). Plants his foot, swings his leg back, and boots the van
    (0.55 s): it goes skidding at you, spinning."""
    a = angry(B('van_kick', 1.2, 'hold'))
    a.rot('leg_r', [(0, [0, 0, 0]), (0.45, [70, 0, 0], 'easeOutQuad'), (0.55, [-110, 0, 0], 'easeInExpo'),
                    (0.8, [-100, 0, 0]), (1.2, [0, 0, 0], 'easeInOutSine')], 'lin')
    a.rot('leg_l', [(0, [0, 0, 0]), (0.45, [-14, 0, 0]), (0.55, [10, 0, 0]), (1.2, [0, 0, 0])])
    a.rot('torso', [(0, [0, 0, 0]), (0.45, [16, 0, 0]), (0.55, [-26, 0, 0], 'easeInExpo'), (1.2, [0, 0, 0])], 'lin')
    for arm, s in (('arm_r', 1), ('arm_l', -1)):
        a.rot(arm, [(0, [-20, 0, 24 * s]), (0.45, [-60, 0, 60 * s]), (0.55, [20, 0, 90 * s], 'easeInExpo'),
                    (1.2, [-20, 0, 24 * s])], 'lin')
    a.scale('body', [(0, [1, 1, 1]), (0.45, [1.08, 0.94, 1.08]), (0.55, [0.92, 1.1, 0.92], 'easeInExpo'), (1.2, [1, 1, 1])], 'lin')
    a.sound(0.4, 'grunt').sound(0.55, 'slam')
    return fought(a, .55, both=True, clear='', weapon=None)


def b_grab_lunge():
    """1.2 s, held (BossState.GRAB, AI-driven). Crouches with both stubs back (to 0.4 s), then throws
    himself at you, arms out to grab (the lunge is the entity's motion), and holds there."""
    a = angry(B('grab_lunge', 1.2, 'hold'))
    for arm, s in (('arm_r', 1), ('arm_l', -1)):
        a.rot(arm, [(0, [-20, 0, 24 * s]), (0.35, [40, 0, 30 * s], 'easeOutQuad'), (0.5, [-95, -14 * s, 6 * s], 'easeInExpo'),
                    (1.2, [-95, -14 * s, 6 * s])], 'lin')
        stretch(a, arm, [(0, 1), (0.35, 1), (0.5, 1.8, 'easeInExpo'), (1.2, 1.8)])
    a.rot('torso', [(0, [0, 0, 0]), (0.35, [26, 0, 0]), (0.5, [-8, 0, 0], 'easeInExpo'), (1.2, [-4, 0, 0])], 'lin')
    a.pos('root', [(0, [0, 0, 0]), (0.35, [0, -3, 0]), (0.5, [0, 1, 0], 'easeInExpo'), (1.2, [0, 0, 0])], 'lin')
    a.scale('body', [(0, [1, 1, 1]), (0.35, [1.12, 0.88, 1.12]), (0.5, [0.9, 1.12, 0.9], 'easeInExpo'), (1.2, [1, 1, 1])], 'lin')
    a.sound(0.3, 'grunt').sound(0.45, 'whoosh')
    return fought(a, .5, both=True, clear='', weapon=None)


def b_grab_combo():
    """4.5 s (BossState.GRAB_COMBO, 90 t). He has you, held up in his right fist (the entity holds
    you there): the blowtorch out of his apron (0.6 s), lit (0.8 s), and you are browned for a second
    and a half (0.8-2.2 s); torch tossed, the salt shaker (2.5 s), shaken over you (2.5-3.4 s: Brittle);
    then he winds up (3.7 s) and hurls you (3.95 s)."""
    a = angry(B('grab_combo', 4.5, 'hold'))
    hold = [-112, -10, 8]
    a.rot('arm_r', [(0, [-95, -14, 6]), (0.5, hold, 'easeOutQuad')]
          + [(round(0.8 + 0.2 * i, 2), [hold[0] + (4 if i % 2 else -4), hold[1], hold[2]]) for i in range(14)]
          + [(3.5, hold), (3.75, [-178, 10, 40], 'easeInOutSine'), (3.95, [-50, 0, 10], 'easeInExpo'), (4.5, [-20, 0, 24], 'easeInOutSine')],
          'lin')
    stretch(a, 'arm_r', [(0, 1.8), (0.5, 1.7), (3.5, 1.7), (3.75, 1.4), (3.95, 1.9, 'easeInExpo'), (4.5, 1)])
    a.vis('torch', False, [(0.6, True), (2.35, False)])
    a.scale('torch_flame', [(0, HIDDEN), (0.8 - EPS, HIDDEN), (0.8, [1.3, 1.3, 1.3]), (0.85, SHOWN)]
            + [(round(0.9 + 0.1 * i, 2), [1.1, 1.1, 1.3] if i % 2 else [0.9, 0.9, 1.0]) for i in range(13)]
            + [(2.2, SHOWN), (2.2 + EPS, HIDDEN), (4.5, HIDDEN)], 'lin')
    a.vis('salt_shaker', False, [(2.5, True), (3.45, False)])
    torch_at = [-88, 26, 0]                    # left fist out under you, the nozzle turned up at you
    shake_at = [-96, 30, 0]                    # left fist straight out at you
    l_keys = [(0, [-95, 14, -6]), (0.4, [20, 0, -30], 'easeOutQuad'), (0.6, [10, 0, -20]), (0.8, torch_at, 'easeOutBack')]
    l_keys += [(round(0.9 + 0.15 * i, 2), [torch_at[0] + (6 if i % 2 else -6), torch_at[1] + (8 if i % 2 else -8), 0]) for i in range(9)]
    l_keys += [(2.25, [-120, 0, -60], 'easeOutQuad'), (2.4, [10, 0, -30], 'easeInQuad'), (2.55, shake_at, 'easeOutBack')]
    l_keys += [(round(2.6 + 0.1 * i, 2), [shake_at[0] + (10 if i % 2 else -6), shake_at[1], 0]) for i in range(8)]
    l_keys += [(3.45, [-90, 0, -50], 'easeOutQuad'), (3.75, [-40, 0, -60]), (4.5, [-20, 0, -24], 'easeInOutSine')]
    a.rot('arm_l', l_keys, 'lin')
    stretch(a, 'arm_l', [(0, 1.8), (0.4, 1), (0.8, 1.5), (2.25, 1.5), (2.4, 1), (2.55, 2.0), (3.45, 2.0), (3.75, 1)])
    a.rot('torch', [(0, [75, 0, 0])], 'lin')
    # straight out along his arm, cap first, at you: shaken with flicks of the wrist
    a.rot('salt_shaker', [(0, [0, 0, 0]), (2.5, [0, 0, 0])]
          + [(round(2.6 + 0.1 * i, 2), [14 if i % 2 else -8, 0, 12 if i % 2 else -12]) for i in range(9)], 'lin')
    a.rot('torso', [(0, [-4, 0, 0]), (0.5, [-12, 0, 0]), (2.2, [-10, 0, 0]), (3.5, [-10, 0, 0]), (3.75, [-24, 30, 0], 'easeInOutSine'),
                    (3.95, [24, -30, 0], 'easeInExpo'), (4.5, [0, 0, 0])], 'lin')
    a.scale('body', [(0, [1, 1, 1]), (3.75, [1.04, 0.97, 1.04]), (3.95, [0.94, 1.08, 0.94], 'easeInExpo'), (4.5, [1, 1, 1])], 'lin')
    a.sound(0.6, 'cloth').sound(0.8, 'flick')
    for t in (0.85, 1.35, 1.85):
        a.sound(t, 'torch')
    for t in (1.1, 1.6, 2.1):
        a.sound(t, 'sizzle')
    a.sound(2.35, 'whoosh').sound(2.5, 'cloth')
    for i in range(4):
        a.sound(round(2.65 + 0.2 * i, 2), 'shake')
    a.sound(3.7, 'grunt').sound(3.95, 'roar_small')
    return fought(a, 3.95, both=True, clear='', weapon=None)


# ===================================================================== the rework: defence, chef, drunk, QTE

GUARD_R = [-100, -22, 0]        # both fists up in front of his face, crossed at the wrists:
GUARD_L = [-100, 22, 0]         # the cleavers make an X he looks at you through
GUARD_BLADE_R = [-140, 0, 115]  # solved on the rig (GeckoLib: X and Z flipped): upright, crossing, flat to you
GUARD_BLADE_L = [-140, 0, -115]


def b_guard():
    """1.2 s, held (BossState.GUARD, AI-held up to 24 t). The parry: both cleavers whipped up crossed in
    front of his face (0.12 s), an X he glares through, blades grinding; hit it and he answers at once."""
    a = angry(B('guard', 1.2, 'hold'))
    for c in ('cleaver_r', 'cleaver_l'):
        a.scale(c, [(0, SHOWN)], 'lin')
    a.rot('arm_r', [(0, [-20, 0, 24]), (0.12, GUARD_R, 'easeOutBack')]
          + [(round(0.2 + 0.1 * i, 2), [GUARD_R[0] + (2 if i % 2 else -2), GUARD_R[1], 0]) for i in range(10)], 'lin')
    a.rot('arm_l', [(0, [-20, 0, -24]), (0.12, GUARD_L, 'easeOutBack')]
          + [(round(0.2 + 0.1 * i, 2), [GUARD_L[0] + (-2 if i % 2 else 2), GUARD_L[1], 0]) for i in range(10)], 'lin')
    stretch(a, 'arm_r', [(0, 1), (0.12, 2.0)])          # the fists in front of his face, crossed
    stretch(a, 'arm_l', [(0, 1), (0.12, 2.0)])
    a.rot('torso', [(0, [0, 0, 0]), (0.12, [12, 0, 0], 'easeOutQuad'), (1.2, [12, 0, 0])], 'lin')
    a.pos('root', [(0, [0, 0, 0]), (0.12, [0, -2, 0], 'easeOutQuad'), (1.2, [0, -2, 0])], 'lin')
    for leg, s in (('leg_r', 1), ('leg_l', -1)):
        a.rot(leg, [(0, [0, 0, 0]), (0.12, [-24 * s, 0, 8 * s]), (1.2, [-24 * s, 0, 8 * s])], 'lin')
    # the blades turned up off the fists and flat to you, leaning in to cross
    a.rot('cleaver_r', [(0, [0, 0, 0]), (0.12, GUARD_BLADE_R, 'easeOutBack'), (1.2, GUARD_BLADE_R)], 'lin')
    a.rot('cleaver_l', [(0, [0, 0, 0]), (0.12, GUARD_BLADE_L, 'easeOutBack'), (1.2, GUARD_BLADE_L)], 'lin')
    a.sound(0.08, 'clank')
    return fought(a, .4, both=True, clear='', weapon=None)


def b_riposte_wind():
    """0.6 s (BossState.RIPOSTE_WIND, 12 t). What tells you to go: behind the X he sinks and coils back on his heels, the blades grinding in to his chest, a glint off them, shaking to be let go."""
    a = angry(B('riposte_wind', 0.6, 'hold'))
    for c in ('cleaver_r', 'cleaver_l'):
        a.scale(c, [(0, SHOWN)], 'lin')
    a.rot('cleaver_r', [(0, GUARD_BLADE_R)], 'lin')
    a.rot('cleaver_l', [(0, GUARD_BLADE_L)], 'lin')
    coil = dict(hip=[-12, 0, 0], at=[0, -3.4, 4.0], torso=[-8, 0, 0], body=.84, r=GUARD_R, rr=1.5, l=GUARD_L, lr=1.5, leg_r=[-6, 0, 10], leg_l=[40, 0, -9], **HOME)
    fa.poses(a, [
        (0, None, dict(hip=[0, 0, 0], at=[0, -2, 0], torso=[12, 0, 0], body=.95, r=GUARD_R, rr=2.0, l=GUARD_L, lr=2.0, leg_r=[-24, 0, 8], leg_l=[24, 0, -8], **HOME)),
        (.30, 'easeOutQuad', coil),
        (.40, 'easeInOutSine', dict(coil, hip=[-12, 0, 1.5])),
        (.50, 'easeInOutSine', dict(coil, hip=[-13, 0, -1.5])),
        (.60, 'easeInOutSine', dict(hip=[-6, 0, 0], at=[0, -2.4, 2.4], torso=[-4, 0, 0], body=.88, rr=1.7, lr=1.7, leg_r=[-10, 0, 9], leg_l=[34, 0, -8])),
    ], wrist=None)
    a.sound(.04, 'tell_heavy')
    return fought(a, both=True, clear='', weapon=None)


def b_riposte():
    """0.9 s (BossState.RIPOSTE, 18 t). Off the parry: the crossed cleavers shoved into you (0.25 s), torn back over both shoulders, and down across you like scissors (0.6 s)."""
    a = angry(B('riposte', 0.9, 'hold'))
    for c in ('cleaver_r', 'cleaver_l'):
        a.scale(c, [(0, SHOWN)], 'lin')
    a.rot('cleaver_r', [(0, GUARD_BLADE_R), (.25, GUARD_BLADE_R), (.40, [30, 0, 0], 'easeInOutSine'), (.46, [40, 0, 0]), (.62, [-12, 0, 0], 'easeInCubic'), (.9, [0, 0, 0], 'easeInOutSine')], 'lin')
    a.rot('cleaver_l', [(0, GUARD_BLADE_L), (.25, GUARD_BLADE_L), (.40, [30, 0, 0], 'easeInOutSine'), (.46, [40, 0, 0]), (.62, [-12, 0, 0], 'easeInCubic'), (.9, [0, 0, 0], 'easeInOutSine')], 'lin')
    fa.poses(a, [
        (0, None, dict(hip=[0, 0, 0], at=[0, -2, 0], torso=[12, 0, 0], body=.95, r=GUARD_R, rr=2.0, l=GUARD_L, lr=2.0, leg_r=[-24, 0, 8], leg_l=[24, 0, -8], **HOME)),
        (.13, 'easeOutQuad', dict(hip=[-6, 0, 0], at=[0, -2.4, 2.4], torso=[-4, 0, 0], body=.88, rr=1.7, lr=1.7, leg_r=[-10, 0, 9], leg_l=[34, 0, -8])),
        (.25, 'strike', dict(hip=[10, 0, 0], at=[0, -.6, -4.0], torso=[20, 0, 0], body=1.12, rr=2.5, lr=2.5, leg_r=[-40, 0, 6], leg_l=[34, 0, -8])),
        (.42, 'easeOutQuad', dict(hip=[-8, 0, 0], at=[0, 1.6, -1.4], torso=[-18, 0, 0], body=1.12, **two([-176, 30, 70], 1.35), leg_r=[-26, 0, 8], leg_l=[18, 0, -8])),
        (.50, 'easeInOutSine', dict(torso=[-22, 0, 0], **two([-184, 34, 76], 1.4))),
        (.60, 'strike', dict(hip=[16, 0, 0], at=[0, -1.4, -3.8], torso=[26, 0, 0], body=.84, **two([-62, -26, 0], 1.8), r_at=[-1, 0, -5], l_at=[1, 0, -5], leg_r=[-36, 0, 10], leg_l=[-20, 0, -10])),
        (.68, 'easeOutQuad', dict(hip=[14, 0, 0], at=[0, -2.0, -3.0], torso=[24, 0, 0], body=.92, **two([-40, -40, 0], 1.4))),
        (.90, 'easeInOutSine', dict(GUARD_POSE, **HOME)),
    ], wrist=None)
    a.sound(0.2, 'clank').sound(0.40, 'tell_heavy').sound(0.55, 'swing').sound(0.6, 'slam')
    return fought(a, .25, .6, both=True, clear='', weapon=None)


def b_evade():
    """0.5 s (BossState.EVADE, 10 t). The drunk's sidestep: he folds in the middle and your swing goes over him, one leg out, and he is up again grinning, already coming."""
    a = angry(B('evade', 0.5, 'hold'))
    fa.poses(a, [
        (0, None, dict(GUARD_POSE, wrist=[0, 0, 0], **HOME)),
        (.10, 'easeOutQuad', dict(hip=[-10, -8, -20], at=[-2.0, -3.4, 1.4], torso=[-24, 0, -12], body=.84, r=[-130, 0, 84], rr=1.2, l=[-60, 0, -96], lr=1.3, leg_r=[-14, 0, 6], leg_l=[-10, 0, -40])),
        (.26, 'easeInOutSine', dict(hip=[-4, 6, -10], at=[-1.0, 1.2, .6], torso=[-14, 6, -6], body=1.10, r=[-90, 0, 74], l=[-80, 0, -70], leg_r=[24, 0, 8], leg_l=[-18, 0, -18])),
        (.40, 'easeInQuad', dict(hip=[8, 4, 0], at=[0, -2.4, 0], torso=[12, 6, 0], body=.86, r=[-30, 0, 44], rr=1.0, l=[-34, 0, -44], lr=1.0, leg_r=[-20, 0, 9], leg_l=[-14, 0, -9])),
        (.50, 'easeOutQuad', dict(GUARD_POSE, wrist=[0, 0, 0])),
    ], wrist=None)
    a.sound(0.03, 'whoosh').sound(0.4, 'step')
    return fought(a, both=True)


def b_cleaver_toss():
    """1.5 s (BossState.CLEAVER_TOSS, 30 t). Los Tres Chefs: both cleavers out and crossed high over his
    head (0.15 s), clashed together three times as his echoes blink in (0.1 / 0.4 / 0.7 s), then
    pointed at you (1.0 s), crouched to come after them."""
    a = angry(B('cleaver_toss', 1.5, 'hold'))
    for c in ('cleaver_r', 'cleaver_l'):
        a.scale(c, [(0, SHOWN)], 'lin')
    up_r, up_l = [-165, -20, 10], [-165, 20, -10]
    clash_r, clash_l = [-170, -32, 4], [-170, 32, -4]
    keys_r = [(0, [-20, 0, 24]), (0.15, up_r, 'easeOutBack')]
    keys_l = [(0, [-20, 0, -24]), (0.15, up_l, 'easeOutBack')]
    for t in (0.1, 0.4, 0.7):
        keys_r += [(round(t + 0.08, 2), clash_r, 'easeInExpo'), (round(t + 0.2, 2), up_r, 'easeOutQuad')]
        keys_l += [(round(t + 0.08, 2), clash_l, 'easeInExpo'), (round(t + 0.2, 2), up_l, 'easeOutQuad')]
    keys_r = [k for k in keys_r if k[0] >= 0.15 or k[0] == 0]
    keys_l = [k for k in keys_l if k[0] >= 0.15 or k[0] == 0]
    keys_r += [(1.0, [-90, 10, 20], 'easeInExpo'), (1.5, [-70, 0, 24], 'easeInOutSine')]
    keys_l += [(1.0, [-90, -10, -20], 'easeInExpo'), (1.5, [-70, 0, -24], 'easeInOutSine')]
    a.rot('arm_r', keys_r, 'lin')
    a.rot('arm_l', keys_l, 'lin')
    stretch(a, 'arm_r', [(0, 1), (0.15, 1.3), (0.9, 1.3), (1.0, 1.5, 'easeInExpo'), (1.5, 1.1)])
    stretch(a, 'arm_l', [(0, 1), (0.15, 1.3), (0.9, 1.3), (1.0, 1.5, 'easeInExpo'), (1.5, 1.1)])
    a.rot('torso', [(0, [0, 0, 0]), (0.15, [-14, 0, 0], 'easeOutQuad'), (0.9, [-14, 0, 0]), (1.0, [22, 0, 0], 'easeInExpo'),
                    (1.5, [16, 0, 0])], 'lin')
    a.pos('root', [(0, [0, 0, 0]), (0.15, [0, 1, 0]), (0.9, [0, 1, 0]), (1.0, [0, -2.5, -1], 'easeInExpo'), (1.5, [0, -2, 0])], 'lin')
    for leg, sg in (('leg_r', 1), ('leg_l', -1)):
        a.rot(leg, [(0, [0, 0, 0]), (0.9, [0, 0, 4 * sg]), (1.0, [-26 * sg, 0, 10 * sg]), (1.5, [-24 * sg, 0, 8 * sg])], 'lin')
    for t in (0.18, 0.48, 0.78):
        a.sound(t, 'clank')
    a.sound(0.95, 'roar_small')
    return fought(a, 1.0, both=True, clear='', weapon=None)


def b_echo_throw():
    """2.2 s (PaponEchoEntity.LIFE, 44 t; the echo plays it on his model). Blinks in crouched, the
    right cleaver cocked back over his shoulder (0.3-0.75 s), hurled at 0.8 s (THROW_1, 16 t), then the
    left (cocked 0.95-1.35 s, hurled 1.4 s, THROW_2, 28 t), then drifts back as he fades."""
    a = angry(B('echo_throw', 2.2, 'hold'))
    a.vis('cleaver_r', True, [(0.8, False)])
    a.vis('cleaver_l', True, [(1.4, False)])
    a.rot('arm_r', [(0, [-20, 0, 24]), (0.3, [-200, 0, 30], 'easeOutQuad'), (0.75, [-215, 0, 34]),
                    (0.8, [-70, -20, 10], 'easeInExpo'), (1.0, [-50, -10, 20]), (2.2, [-20, 0, 24], 'easeInOutSine')], 'lin')
    stretch(a, 'arm_r', [(0, 1), (0.3, 1.2), (0.75, 1.25), (0.8, 1.7, 'easeInExpo'), (1.0, 1)])
    a.rot('arm_l', [(0, [-20, 0, -24]), (0.95, [-30, 0, -30]), (1.3, [-200, 0, -30], 'easeOutQuad'), (1.35, [-215, 0, -34]),
                    (1.4, [-70, 20, -10], 'easeInExpo'), (1.6, [-50, 10, -20]), (2.2, [-20, 0, -24], 'easeInOutSine')], 'lin')
    stretch(a, 'arm_l', [(0, 1), (1.3, 1.2), (1.35, 1.25), (1.4, 1.7, 'easeInExpo'), (1.6, 1)])
    a.rot('torso', [(0, [10, 0, 0]), (0.3, [-18, 20, 0], 'easeOutQuad'), (0.75, [-22, 26, 0]), (0.8, [26, -24, 0], 'easeInExpo'),
                    (1.0, [8, 0, 0]), (1.3, [-18, -20, 0], 'easeOutQuad'), (1.35, [-22, -26, 0]), (1.4, [26, 24, 0], 'easeInExpo'),
                    (1.6, [8, 0, 0]), (2.2, [0, 0, 0])], 'lin')
    for leg, sg in (('leg_r', 1), ('leg_l', -1)):
        a.rot(leg, [(0, [-20 * sg, 0, 6 * sg]), (2.2, [-10 * sg, 0, 4 * sg])], 'lin')
    a.pos('root', [(0, [0, -3, 0]), (0.3, [0, 0, 0], 'easeOutBack'), (1.8, [0, 0, 0]), (2.2, [0, 2, 4], 'easeInQuad')], 'lin')
    a.sound(0.78, 'swing').sound(1.38, 'swing')
    return fought(a, .8, 1.4, both=True, clear='', weapon=None)


def b_burrito_toss():
    """1.8 s (BossState.BURRITO_TOSS, 36 t). A giant tortilla up on his fist, spun like a pizza, all of him going round under it to keep it up (0.2-0.8 s); a dip; and it leaves flat at
    you (1.0 s): where it lands, whoever is under it is a burrito."""
    a = angry(B('burrito_toss', 1.8, 'hold'))
    a.vis('tortilla', False, [(0.12, True), (1.0, False)])
    a.rot('tortilla', [(0, [0, 0, 0]), (0.15, [0, 0, 0]), (0.9, [0, -1260, 0], 'easeInQuad'), (1.0, [0, -1500, 0])], 'lin')
    a.scale('tortilla', [(.12, [.35, 1, .35]), (.5, [.85, 1, .85], 'easeOutQuad'), (.8, [1, 1, 1], 'easeInOutSine'), (.999, [1, 1, 1])], 'lin')
    up = dict(r=[-178, 0, 12], rr=1.4)
    fa.poses(a, [
        (0, None, dict(GUARD_POSE, wrist=[0, 0, 0], **HOME)),
        (.18, 'easeOutBack', dict(hip=[0, 0, 5], at=[1.2, .4, 0], torso=[-10, 0, 4], body=1.08, l=[-60, 0, -70], lr=1.2, leg_r=[-10, 0, 8], leg_l=[14, 0, -8], **up)),
        (.36, 'easeInOutSine', dict(hip=[5, 6, 0], at=[0, -.6, -1.4], torso=[-12, 6, 0], l=[-80, 0, -84], leg_r=[14, 0, 8], leg_l=[-10, 0, -8], r=[-186, 0, 8])),
        (.52, 'easeInOutSine', dict(hip=[0, 0, -6], at=[-1.4, .4, 0], torso=[-12, 0, -5], l=[-50, 0, -92], leg_r=[-12, 0, 8], leg_l=[12, 0, -8], r=[-178, 0, 2])),
        (.68, 'easeInOutSine', dict(hip=[-5, -6, 0], at=[0, .6, 1.4], torso=[-14, -6, 0], l=[-80, 0, -84], leg_r=[12, 0, 8], leg_l=[-14, 0, -8], r=[-172, 0, 10])),
        (.88, 'easeInOutSine', dict(hip=[-4, 13, 6], at=[1.2, -2.8, 2.0], torso=[-16, 20, 8], body=.86, r=[-168, 30, 56], rr=1.3, l=[-90, 14, -14], lr=1.35, leg_r=[-10, 0, 12], leg_l=[-36, 0, -6])),
        (1.00, 'strike', dict(hip=[10, -10, -4], at=[-.4, .6, -4.0], torso=[20, -18, -5], body=1.14, r=[-86, -24, 4], rr=1.8, r_at=[0, 0, -6], l=[26, 0, -60], lr=1.1, leg_r=[-20, 0, 5], leg_l=[26, 0, -9])),
        (1.14, 'easeOutQuad', dict(hip=[14, -17, -6], at=[-1.0, -1.0, -4.2], torso=[22, -26, -7], body=.93, r=[-64, -62, 0], rr=1.4, r_at=[2, 0, -8], l=[42, 0, -70], leg_r=[46, 0, 6], leg_l=[-10, 0, -10])),
        (1.45, 'easeInOutSine', dict(hip=[4, -4, 0], at=[0, -.8, -1.0], torso=[8, -4, 0], body=1.0, r=[-40, 0, 30], rr=1.0, r_at=[0, 0, 0], l=[-10, 0, -40], lr=1.0, leg_r=[6, 0, 7], leg_l=[0, 0, -7])),
        (1.80, 'easeInOutSine', dict(GUARD_POSE, wrist=[0, 0, 0])),
    ], wrist=None)
    a.sound(0.14, 'cloth').sound(0.4, 'whoosh').sound(0.62, 'whoosh').sound(0.76, 'tell').sound(0.96, 'swing')
    return fought(a, 1.0, clear='')


def b_drunk_swig():
    """0.7 s (BossState.DRUNK_SWIG, 14 t). THE TELL for the drunken flurry: he throws his head back and empties the bottle (0.1-0.5 s), smashes it at his feet, eyes going wide. What
    follows cannot be stopped."""
    a = angry(B('drunk_swig', 0.7, 'hold'))
    a.vis('bottle', False, [(0.05, True), (0.56, False)])
    a.scale('bottle_liquid', [(0, [1, 0.6, 1]), (0.15, [1, 0.6, 1]), (0.45, [1, 0, 1])], 'lin')
    a.rot('bottle', [(0, [0, 0, 0]), (0.12, BOTTLE_UP), (0.42, BOTTLE_UP), (.5, [0, 0, 0])], 'lin')
    a.scale('blush', [(0, [0, 0, 0]), (0.6, [1.2, 2.6, 1])], 'lin')
    fa.poses(a, [
        (0, None, dict(GUARD_POSE, wrist=[0, 0, 0], **HOME)),
        (.12, 'easeOutQuad', dict(hip=[-8, 0, 3], at=[0, .4, 1.0], torso=[-20, 0, 0], body=1.05, r=DRINK_R, rr=1.6, l=[-20, 0, -70], lr=1.1, leg_r=[10, 0, 9], leg_l=[-12, 0, -9])),
        (.42, 'easeInOutSine', dict(hip=[-13, 0, -4], at=[0, .9, 1.8], torso=[-28, 0, 0], body=1.14, r=[DRINK_R[0] - 12, DRINK_R[1], 0], rr=1.7, l=[-40, 0, -88])),
        (.56, 'strike', dict(hip=[10, 6, 0], at=[0, -2.4, -1.0], torso=[18, 8, 0], body=.84, r=[-20, 0, 56], rr=1.5, l=[-30, 0, -60], leg_r=[-16, 0, 12], leg_l=[-16, 0, -12])),
        (.70, 'easeOutBack', dict(hip=[-2, 0, 6], at=[.8, .8, 0], torso=[-8, 10, 6], body=1.12, r=[10, 20, 70], rr=1.2, l=[-60, 0, -64], leg_r=[8, 0, 10], leg_l=[-8, 0, -9])),
    ], wrist=None)
    a.sound(0.15, 'glug').sound(0.32, 'glug').sound(0.56, 'smash').sound(0.6, 'tell_heavy').sound(0.62, 'roar_small')
    return fought(a, both=True, clear='')


def b_drunk_flurry():
    """3.0 s (BossState.DRUNK_FLURRY, 60 t). Plastered and unstoppable: five haymakers off alternate fists, each one falling off the last and thrown from wherever that left him (hits
    0.5 / 0.85 / 1.2 / 1.55 / 1.9 s); then he climbs up on his toes with both fists locked over his head, sways there, and comes down with everything (2.5 s)."""
    a = angry(B('drunk_flurry', 3.0, 'hold'))
    hits = (.5, .85, 1.2, 1.55, 1.9)
    rows = [(0, None, dict(hip=[-2, 0, 6], at=[.8, .8, 0], torso=[-8, 10, 6], body=1.12, r=[10, 20, 70], rr=1.2, l=[-60, 0, -64], lr=1.0, leg_r=[8, 0, 10], leg_l=[-8, 0, -9], **HOME))]
    for i, t in enumerate(hits):
        s = 1 if i % 2 == 0 else -1
        k = 1 + .08 * i                                   # (wilder and wilder)
        f, o = ('r', 'l') if s > 0 else ('l', 'r')
        wind = {'hip': [-5, 12 * s, 11 * s * k], 'at': [2.0 * s, -.6, 1.6], 'torso': [-8, 20 * s, 9 * s], 'body': 1.04, f: [36, 24 * s, 74 * s], f + 'r': 1.05, f + '_at': [-1 * s, 0, 1], o: [-74, 0, -52 * s], o + 'r': 1.1,
                o + '_at': [0, 0, 0], 'leg_r': [22 * s, 0, 12], 'leg_l': [-22 * s, 0, -12]}
        hit = {'hip': [12, -11 * s, -7 * s], 'at': [-1.0 * s, -.4, -4.4], 'torso': [20, -20 * s, -7 * s], 'body': 1.10, f: [-94, -24 * s, 6 * s], f + 'r': 2.0, f + '_at': [0, 0, -6], o: [34, 0, -62 * s], o + 'r': 1.0,
               'leg_r': [-34 * s, 0, 6], 'leg_l': [34 * s, 0, -6]}
        past = {'hip': [14, -17 * s, -12 * s * k], 'at': [-2.2 * s, -1.6, -3.6], 'torso': [22, -26 * s, -10 * s], 'body': .92, f: [-78, -64 * s, 0], f + 'r': 1.4, f + '_at': [2 * s, 0, -8]}
        rows += [(round(t - .13, 3), 'easeOutQuad', wind), (t, 'strike', hit), (round(t + .09, 3), 'easeOutQuad', past)]
        a.sound(round(t - .2, 2), 'hiccup' if i == 2 else 'grunt').sound(round(t - .16, 2), 'tell').sound(round(t - .04, 2), 'swing')
    rows += [
        (2.10, 'easeInOutSine', dict(hip=[4, 0, -9], at=[-1.4, -2.0, 0], torso=[8, 0, -6], body=.88, **two([-40, 0, 44], 1.0), r_at=[0, 0, 0], l_at=[0, 0, 0], **legs(-14, -14, 10))),
        (2.28, 'easeOutBack', dict(hip=[-10, 0, 5], at=[.8, 2.4, 1.2], torso=[-24, 0, 4], body=1.18, **two([-196, 0, 8], 1.55), **legs(16, 10, 6))),
        (2.40, 'easeInOutSine', dict(hip=[-14, 0, -4], at=[-.6, 3.4, 1.8], torso=[-30, 0, -3], body=1.22, **two([-204, 0, 8], 1.65), **legs(-20, -26, 7))),
        (2.50, 'strike', dict(hip=[24, 0, 0], at=[0, -.6, -3.6], torso=[36, 0, 0], body=.74, **two([-42, 0, 4], 1.8), **legs(-34, -30, 13))),
        (2.60, 'easeOutQuad', dict(hip=[18, 0, 0], at=[0, -2.6, -2.8], torso=[34, 0, 0], body=.90, **two([-36, 0, 12], 1.5), **legs(-16, -16, 13))),
        (3.00, 'easeInOutSine', dict(hip=[6, 0, 4], at=[0, -1.4, -.6], torso=[14, 0, 0], body=.98, **two([-24, 0, 36], 1.0), **legs(-6, 6, 8))),
    ]
    fa.poses(a, rows, wrist=None)
    a.scale('blush', [(0, [1.2, 2.6, 1]), (2.4, [1.2, 2.6, 1]), (3.0, [0, 0, 0])], 'lin')
    a.sound(2.2, 'tell_heavy').sound(2.45, 'swing').sound(2.5, 'slam').sound(2.8, 'hiccup')
    return fought(a, *hits, 2.5, both=True, clear='')


def b_haymaker():
    """3.3 s (BossState.HAYMAKER, 66 t). The feint: he is finished, look at him: he reels one way, the other, goes down on a knee, gets up again worse (0-1.4 s); then he is not drunk at
    all, dead still, his eye catching the light (1.5 s), his right all the way back (1.75 s), and eight blocks of haymaker (1.8 s). It takes him with it: flat on his face (2.15 s),
    and there he lies (to 2.8 s)."""
    a = angry(B('haymaker', 3.3, 'hold'))
    fa.poses(a, [
        (0, None, dict(hip=[0, 0, 4], at=[0, -.4, 0], torso=[8, 0, 0], body=1.0, **two([-20, 0, 36], 1.0), leg_r=[6, 0, 8], leg_l=[-6, 0, -8], **HOME)),
        (.24, 'easeInOutSine', dict(hip=[-10, 10, 17], at=[2.6, -.6, 1.4], torso=[-14, 8, 8], body=1.05, r=[-150, 0, 80], l=[-10, 0, -80], leg_r=[14, 0, 20], leg_l=[-24, 0, 6])),
        (.52, 'easeInOutSine', dict(hip=[8, -12, -19], at=[-3.0, -.8, -.6], torso=[16, -10, -9], body=.96, r=[-20, 0, 86], l=[-156, 0, -78], leg_r=[-26, 0, -8], leg_l=[16, 0, -22])),
        (.78, 'easeInOutSine', dict(hip=[-12, 6, 12], at=[1.8, -.4, 2.4], torso=[-18, 6, 6], body=1.06, r=[-96, 0, 92], l=[-30, 0, -92], leg_r=[30, 0, 16], leg_l=[-14, 0, -4])),
        (1.02, 'easeInQuad', dict(hip=[20, -4, -6], at=[-.4, -4.6, 0], torso=[26, 0, -6], body=.84, **two([-6, 0, 30], 1.25), leg_r=[-56, 0, 10], leg_l=[36, 0, -8])),
        (1.26, 'easeInOutSine', dict(hip=[16, 4, 5], at=[.6, -4.0, .4], torso=[30, 0, 4], body=.90, **two([-10, 0, 26], 1.2))),
        (1.44, 'easeInOutSine', dict(hip=[4, 0, 0], at=[0, -1.4, 0], torso=[10, 0, 0], body=1.0, **two([-24, 0, 30], 1.0), leg_r=[-10, 0, 9], leg_l=[10, 0, -9])),
        (1.52, 'easeOutQuad', dict(hip=[0, 0, 0], torso=[4, 0, 0])),
        (1.74, 'easeInOutSine', dict(hip=[-9, 17, 9], at=[1.8, -2.4, 3.6], torso=[-14, 25, 12], body=.90, r=[48, 30, 84], rr=1.1, r_at=[-1, 0, 2], l=[-94, 16, -8], lr=1.5, leg_r=[24, 0, 14], leg_l=[-40, 0, -4])),
        (1.80, 'strike', dict(hip=[14, -11, -5], at=[-.6, .8, -5.4], torso=[20, -20, -6], body=1.22, r=[-96, -14, 4], rr=2.3, r_at=[0, 0, -7], l=[40, 0, -66], lr=1.0, leg_r=[-14, 0, 5], leg_l=[40, 0, -8])),
        (1.92, 'easeOutQuad', dict(hip=[30, -18, -9], at=[-1.2, 1.2, -5.0], torso=[20, -28, -9], body=1.10, r=[-84, -56, 0], rr=1.7, r_at=[2, 0, -8], leg_r=[50, 0, 8], leg_l=[20, 0, -10])),
        (2.14, 'easeInQuad', dict(hip=[90, 0, 0], at=[0, 5.8, -3], torso=[0, 0, 0], body=[1.26, 1.04, .72], **two([-168, 0, 34], 1.4), r_at=[0, 0, 0], leg_r=[-20, 0, 10], leg_l=[-14, 0, -10])),
        (2.24, 'easeOutQuad', dict(hip=[84, 0, 3], at=[0, 11.0, -3], body=[.95, 1.02, 1.08], leg_r=[14, 0, 10], leg_l=[20, 0, -10])),
        (2.34, 'easeInQuad', dict(hip=[88, 0, 0], at=[0, 7.8, -3], body=1.0, leg_r=[0, 0, 12], leg_l=[4, 0, -12])),
        (2.80, 'easeInOutSine', dict(hip=[87, 0, 0], at=[0, 7.8, -3], torso=[2, 0, 0], body=[1.03, 1.0, .97], **two([-160, 0, 44], 1.3))),
        (3.00, 'easeInOutSine', dict(hip=[54, 0, 0], at=[0, 5.4, 0], torso=[12, 0, 0], body=.92, **two([-60, 0, 26], 1.3), leg_r=[-36, 0, 9], leg_l=[-20, 0, -9])),
        (3.18, 'easeInOutSine', dict(hip=[2, 6, 4], at=[0, -1.4, 0], torso=[10, 6, 4], body=.96, **two([-24, 0, 36], 1.0), leg_r=[-8, 0, 8], leg_l=[8, 0, -8])),
        (3.30, 'easeInOutSine', dict(GUARD_POSE, wrist=[0, 0, 0])),
    ], wrist=None)
    a.scale('blush', [(0, [1.2, 2.6, 1]), (1.44, [1.2, 2.6, 1]), (1.52, [0, 0, 0])], 'lin')
    a.sound(0.3, 'hiccup').sound(0.86, 'hiccup').sound(1.02, 'thud').sound(1.5, 'tell_heavy').sound(1.7, 'roar_small').sound(1.76, 'swing').sound(2.14, 'thud').sound(2.9, 'grunt')
    return fought(a, 1.8, both=True, clear='')


def b_comal_slam():
    """2.0 s (BossState.COMAL_SLAM, 40 t). The comal in both fists, up over his head and up in the air after it (to 0.8 s); flat on the ground with him on top (0.9 s): it rings, and the
    ground round him is a griddle. He blows on his fingers."""
    a = angry(B('comal_slam', 2.0, 'hold'))
    a.scale('comal', [(0, SHOWN)], 'lin')
    a.rot('comal', [(0, [0, 0, 0]), (.36, [10, 0, -20], 'easeInOutSine'), (0.78, [24, 0, -30], 'easeInOutSine'), (0.9, [-14, 0, 0], 'easeInCubic'), (1.3, [-6, 0, 0]), (1.6, [0, 0, 0], 'easeInOutSine')], 'lin')
    fa.poses(a, [
        (0, None, dict(GUARD_POSE, wrist=[0, 0, 0], **HOME)),
        (.20, 'easeOutQuad', dict(hip=[10, -8, 0], at=[0, -3.2, .6], torso=[16, -12, 0], body=.84, r=[-50, -10, 14], rr=1.1, l=[20, 0, -40], lr=1.1, **legs(-30, -30, 11))),
        (.44, 'easeOutBack', dict(hip=[-8, 0, 0], at=[0, 3.4, .8], torso=[-20, 0, 0], body=1.18, r=[-186, 0, 12], rr=1.4, l=[-188, 0, -10], lr=1.45, **legs(18, 10, 6))),
        (.78, 'easeInOutSine', dict(hip=[-13, 0, 0], at=[0, 6.4, 1.2], torso=[-28, 0, 0], body=1.10, r=[-200, 0, 12], rr=1.5, l=[-202, 0, -10], lr=1.55, **legs(-50, -58, 9))),
        (.90, 'strike', dict(hip=[24, 0, 0], at=[0, -1.4, -3.0], torso=[34, 0, 0], body=.74, r=[-50, -24, 0], r_at=[2, 0, -4], rr=1.6, l=[-46, 28, 0], l_at=[-5, 0, -5], lr=1.65, **legs(-36, -32, 14))),
        (1.00, 'easeOutQuad', dict(hip=[20, 0, 0], at=[0, -2.6, -2.6], torso=[32, 0, 0], body=.90, **legs(-20, -20, 14))),
        (1.30, 'easeInOutSine', dict(hip=[18, 0, 0], at=[0, -2.4, -2.4], torso=[30, 0, 0], body=.94)),
        (1.46, 'easeOutBack', dict(hip=[-4, 0, 0], at=[0, .8, .6], torso=[-8, 0, 0], body=1.08, r=[-96, -34, 0], rr=1.3, r_at=[0, 0, -5], l=[-10, 0, -34], l_at=[0, 0, 0], lr=1.0, **legs(8, -4, 8))),
        (1.60, 'easeInOutSine', dict(hip=[2, 0, 0], at=[0, 0, 0], torso=[6, 0, 0], body=1.05, r=[-104, -38, 0])),
        (1.74, 'easeInOutSine', dict(torso=[14, 0, 0], body=.94, r=[-98, -38, 0])),
        (2.00, 'easeInOutSine', dict(GUARD_POSE, wrist=[0, 0, 0], **HOME)),
    ], wrist=None)
    a.sound(0.2, 'grunt').sound(0.42, 'jump').sound(0.6, 'tell_heavy').sound(0.88, 'clank').sound(0.9, 'slam').sound(1.1, 'sizzle').sound(1.66, 'puff')
    return fought(a, .9, both=True, clear='')


# ---------------------------------------------------------------- his kitchen (2026-12-26, boss/Cocina): El Trompo, ¡Orden lista!, Salsa roja / salsa verde

CARRY = [-184, 0, -14]


def b_trompo():
    """2.4 s (BossState.TROMPO, 48 t; the spit goes where TrompoEntity.carry says on the same clock). Both hands over his shoulders for something down his back (0.2 s); up it comes, his knees
    going under it (0.45), over his head and held there (0.7 to 1.1), his whole back behind it; down (1.3). He leans on it a moment; then, arms wide: al PASTOR."""
    a = angry(B('trompo', 2.4, 'hold'))
    fa.poses(a, [
        (0, None, dict(GUARD_POSE, wrist=[0, 0, 0], **HOME)),
        (.20, 'easeOutQuad', dict(hip=[8, 0, 0], at=[0, -2.4, 1.0], torso=[22, 0, 0], body=.88, **two([-226, 0, -16], 1.1), **legs(-20, -26, 10))),
        (.45, 'easeInOutSine', dict(hip=[4, 0, 2], at=[0, -4.2, 1.6], torso=[10, 0, 3], body=.80, **two([-214, 0, -22], 1.15), **legs(-34, -38, 14))),
        (.70, 'easeOutBack', dict(hip=[-4, 0, -2], at=[0, .6, .4], torso=[-8, 0, -3], body=1.10, **two([-180, 0, -14], 1.2), **legs(6, -8, 10))),
        (.90, 'easeInOutSine', dict(hip=[-5, 0, 2], at=[0, -.4, .8], torso=[-12, 0, 2], body=1.02, **two(CARRY, 1.2), **legs(10, -10, 11))),
        (1.10, 'easeInOutSine', dict(hip=[-10, 0, 0], at=[0, -1.4, 2.4], torso=[-24, 0, 0], body=1.06, **two([-196, 0, -14], 1.2), **legs(24, -16, 11))),
        (1.30, 'strike', dict(hip=[20, 0, 0], at=[0, -2.2, -3.4], torso=[34, 0, 0], body=.78, **two([-84, 4, 8], 1.6), **legs(-40, -24, 13))),
        (1.38, 'easeOutQuad', dict(hip=[17, 0, 0], at=[0, -2.6, -3.0], torso=[30, 0, 0], body=.90, **two([-82, 4, 9], 1.5))),
        (1.52, 'easeInOutSine', dict(hip=[14, 0, 0], at=[0, -2.0, -2.4], torso=[24, 0, 0], body=.94, **two([-80, 6, 12], 1.35))),
        (1.70, 'easeOutBack', dict(hip=[-8, 0, 0], at=[0, 1.0, 1.2], torso=[-20, 0, 0], body=1.14, **two([-70, 0, 92], 1.55), **legs(12, -8, 10))),
        (2.05, 'easeInOutSine', dict(hip=[-6, 0, 0], at=[0, .4, 1.0], torso=[-17, 0, 0], body=1.08, **two([-64, 0, 88], 1.5))),
        (2.40, 'easeInOutSine', dict(GUARD_POSE, wrist=[0, 0, 0], **HOME)),
    ], wrist=None)
    a.sound(.16, 'grunt').sound(.5, 'grunt').sound(.72, 'tell_heavy').sound(1.14, 'swing').sound(1.28, 'step')
    return fought(a, 1.3, both=True, clear='rl', weapon=None)


# the bell on his left palm in front of him, his right hand over it: up, and on the button
PALM_BELL = dict(l=[-66, 30, 0], lr=1.45, l_at=[-2, 0, -5])
OVER_BELL, ON_BELL = dict(r=[-150, -16, 12], rr=1.3, r_at=[1, 0, -3]), dict(r=[-98, -34, 0], rr=1.45, r_at=[2, 0, -5])
AT_BELL = dict(hip=[0, 0, 0], at=[0, 0, 0], torso=[4, 0, 0], body=1.0, wrist=[0, 0, 0], **legs(-6, 6), **PALM_BELL, **OVER_BELL)


def b_orden():
    """0.7 s (BossState.ORDEN, 14 t). The bell from behind him and under your nose; his other hand goes up over it. Listen."""
    a = angry(B('orden', .7, 'hold'))
    fa.poses(a, [
        (0, None, dict(GUARD_POSE, wrist=[0, 0, 0], **HOME)),
        (.18, 'easeOutQuad', dict(hip=[0, 14, 0], at=[0, -1.0, .6], torso=[10, 16, 0], body=.94, l=[44, 0, -22], lr=1.1, l_at=[0, 0, 0], r=[-40, 0, 30], **legs(-8, 10))),
        (.44, 'easeOutBack', dict(hip=[0, -4, 0], at=[0, .4, -1.0], torso=[2, -6, 0], body=1.06, **PALM_BELL, **OVER_BELL)),
        (.70, 'easeInOutSine', AT_BELL),
    ], wrist=None)
    a.sound(.1, 'swing').sound(.42, 'clank')
    return fought(a, both=True, clear='r', weapon=None)


def ding(name, side):
    """0.55 s (11 t), rung at 0.15. All of him goes the way it means: 1 to your left (his right), -1 to your right."""
    a = angry(B(name, .55, 'hold'))
    lean = dict(hip=[2, 0, -7 * side], at=[-2.2 * side, -1.2, -.6], torso=[8, 0, -13 * side], body=.92, leg_r=[-4, 0, 4 + 9 * (side > 0)], leg_l=[4, 0, -4 - 9 * (side < 0)])
    fa.poses(a, [
        (0, None, AT_BELL),
        (.15, 'strike', dict(lean, **ON_BELL)),
        (.22, 'easeOutQuad', dict(lean, body=.98, **OVER_BELL)),
        (.38, 'easeInOutSine', dict(lean, body=1.02, torso=[4, 0, -15 * side])),
        (.55, 'easeInOutSine', AT_BELL),
    ], wrist=None)
    return fought(a, .15, both=True, clear='r', weapon=None)


def b_orden_izq(): return ding('orden_izq', 1)


def b_orden_der(): return ding('orden_der', -1)


def b_orden_todo():
    """0.65 s (13 t). Twice, quick (0.15, 0.30), up on his toes and square to you: all round."""
    a = angry(B('orden_todo', .65, 'hold'))
    fa.poses(a, [
        (0, None, AT_BELL),
        (.15, 'strike', dict(at=[0, -1.4, -.6], torso=[14, 0, 0], body=.90, **ON_BELL)),
        (.22, 'easeOutQuad', dict(at=[0, .6, 0], torso=[2, 0, 0], body=1.06, r=[-122, -24, 6], rr=1.35, r_at=[1, 0, -4])),
        (.30, 'strike', dict(at=[0, -1.4, -.6], torso=[14, 0, 0], body=.88, **ON_BELL)),
        (.42, 'easeOutBack', dict(at=[0, 1.8, 0], torso=[-6, 0, 0], body=1.12, **OVER_BELL)),
        (.65, 'easeInOutSine', AT_BELL),
    ], wrist=None)
    return fought(a, .15, .30, both=True, clear='r', weapon=None)


COILED = dict(hip=[-4, 16, 4], at=[.8, -1.8, 1.6], torso=[-6, 24, 6], body=.92, r=[-112, 50, 86], rr=1.25, r_at=[0, 0, 0], l=[-80, 12, -20], lr=1.2, l_at=[0, 0, 0], leg_r=[18, 0, 12], leg_l=[-22, 0, -5], wrist=[30, 0, 0])


def b_orden_va():
    """0.75 s (15 t). ORDER UP!!!: the bell over his shoulder, the spatula out from behind him, and he winds up."""
    a = angry(B('orden_va', .75, 'hold'))
    a.scale('big_spatula', [(0, HIDDEN), (.28, HIDDEN), (.36, [1.15, 1.15, 1.15]), (.44, SHOWN)], 'lin')
    fa.poses(a, [
        (0, None, AT_BELL),
        (.16, 'easeOutQuad', dict(hip=[-4, -8, 0], at=[0, .8, .8], torso=[-14, -12, 0], body=1.10, l=[-190, 0, -30], lr=1.4, l_at=[0, 0, 0], r=[30, 0, 26], rr=1.1, r_at=[0, 0, 0], **legs(8, -6))),
        (.36, 'easeOutBack', dict(hip=[-2, 6, 2], at=[.2, -.6, .6], torso=[-4, 10, 2], body=1.02, l=[-110, 6, -40], r=[-60, 30, 66], rr=1.2, wrist=[10, 0, 0])),
        (.60, 'easeInOutSine', COILED),
        (.75, 'easeInOutSine', dict(COILED, body=.88)),
    ])
    a.sound(.1, 'whoosh').sound(.3, 'clank').sound(.5, 'tell_heavy')
    return fought(a, .85, clear='rl')


LEFTOVER = dict(hip=[4, -14, -5], at=[-1.0, -1.4, -2.0], torso=[12, -26, -7], body=.96, r=[-82, -62, 0], rr=1.4, r_at=[3, 0, -8], l=[30, 0, -62], lr=1.1, leg_r=[-26, 0, 4], leg_l=[24, 0, -12], wrist=[-16, 0, 0])


def b_orden_corte_izq():
    """0.5 s (10 t), cut at 0.3. From behind his right shoulder, flat, all the way out on your left, round to the front."""
    a = angry(B('orden_corte_izq', .5, 'hold'))
    a.scale('big_spatula', [(0, SHOWN)], 'lin')
    fa.poses(a, [
        (0, None, dict(COILED, hip=[-2, 8, 2], torso=[-2, 10, 2])),
        (.14, 'easeOutQuad', dict(COILED, hip=[-4, 26, 8], torso=[-4, 36, 10], r=[-96, 66, 92], body=.86)),
        (.26, 'strike', dict(hip=[8, 6, 4], at=[-1.2, -2.2, -2.2], torso=[14, 4, 8], body=1.04, r=[-86, 18, 30], rr=1.75, r_at=[0, 0, -5], l=[20, 0, -70], lr=1.15, leg_r=[-32, 0, 10], leg_l=[26, 0, -10], wrist=[0, 0, 0])),
        (.35, 'easeOutQuad', dict(hip=[7, -4, 0], torso=[14, -14, 0], r=[-82, -30, 4], rr=1.55, r_at=[2, 0, -7], wrist=[-12, 0, 0], body=.96)),
        (.50, 'easeInOutSine', LEFTOVER),
    ])
    a.sound(.04, 'step').sound(.18, 'swing')
    return fought(a, .3, clear='rl')


def b_orden_corte_der():
    """0.5 s (10 t), cut at 0.3. Up over his head, his hips the other way round; down and across, all of it on your right."""
    a = angry(B('orden_corte_der', .5, 'hold'))
    a.scale('big_spatula', [(0, SHOWN)], 'lin')
    fa.poses(a, [
        (0, None, dict(LEFTOVER, hip=[2, -4, 0], torso=[2, -8, 0], r=[-130, -20, 10], r_at=[1, 0, -4], wrist=[0, 0, 0])),
        (.14, 'easeOutQuad', dict(hip=[-4, -14, -6], at=[-.8, .4, 1.0], torso=[-10, -22, -8], body=1.04, r=[-176, -12, -8], rr=1.3, r_at=[0, 0, -2], l=[-50, 0, -50], lr=1.1, l_at=[0, 0, 0], leg_r=[10, 0, 8], leg_l=[-14, 0, -6], wrist=[34, 0, 0])),
        (.26, 'strike', dict(hip=[8, -30, -6], at=[1.0, -2.2, -2.0], torso=[14, -40, -8], body=.98, r=[-78, -58, 0], rr=1.8, r_at=[4, 0, -9], l=[40, 0, -78], lr=1.15, leg_r=[-30, 0, 4], leg_l=[20, 0, -14], wrist=[-4, 0, 0])),
        (.35, 'easeOutQuad', dict(hip=[7, -38, -8], torso=[14, -44, -9], r=[-64, -66, 0], rr=1.6, body=.94, wrist=[-20, 0, 0])),
        (.50, 'easeInOutSine', dict(LEFTOVER, hip=[2, -4, 0], torso=[4, -8, 0], r=[-110, -20, 20], r_at=[1, 0, -4], wrist=[0, 0, 0])),
    ])
    a.sound(.04, 'step').sound(.18, 'swing')
    return fought(a, .3, clear='r')


def b_orden_corte_todo():
    """0.65 s (13 t), cut at 0.3. Down on his heels and once round, the spatula an ankle off the ground (jump it)."""
    a = angry(B('orden_corte_todo', .65, 'hold'))
    a.scale('big_spatula', [(0, SHOWN)], 'lin')
    fa.poses(a, [
        (0, None, dict(COILED, hip=[0, 0, 0], torso=[0, 14, 0])),
        (.15, 'easeOutQuad', dict(at=[0, -5.0, 0], torso=[10, 34, 0], body=.72, r=[-40, 40, 80], rr=1.3, r_at=[0, 0, 0], l=[-20, 0, -80], lr=1.3, l_at=[0, 0, 0], leg_r=[-30, 0, 22], leg_l=[-30, 0, -22], wrist=[10, 0, 0])),
        (.26, 'strike', dict(at=[0, -5.4, 0], torso=[14, -10, 0], body=.70, r=[-26, 0, 66], rr=1.85, l=[-10, 0, -96], lr=1.4, wrist=[-6, 0, 0])),
        (.44, 'easeOutQuad', dict(at=[0, -4.6, 0], torso=[12, -16, 0], body=.80, r=[-28, -8, 62], rr=1.6)),
        (.65, 'easeInOutSine', dict(LEFTOVER, hip=[0, 0, 0], torso=[6, 0, 0], r=[-80, 10, 40], r_at=[1, 0, -4])),
    ])
    a.rot('root', [(0, [0, 0, 0]), (.13, [0, 40, 0], 'easeOutQuad'), (.27, [0, -150, 0], 'easeInQuad'), (.48, [0, -360, 0], 'easeOutQuad'), (.485, [0, 0, 0]), (.65, [0, 0, 0])], 'lin')
    a.sound(.02, 'step').sound(.2, 'swing')
    return fought(a, .3, clear='rl')


def b_orden_fin():
    """1.1 s (22 t). Served. The spatula on his shoulder, a wipe of his brow, all of him going up and down: the moment to hit him."""
    a = angry(B('orden_fin', 1.1, 'hold'))
    a.scale('big_spatula', [(0, SHOWN), (.9, SHOWN), (1.0, HIDDEN)], 'lin')
    fa.poses(a, [
        (0, None, LEFTOVER),
        (.25, 'easeOutQuad', dict(hip=[6, 4, 0], at=[0, -2.2, .4], torso=[20, 4, 0], body=.90, r=[-150, 30, 40], rr=1.1, r_at=[0, 0, 0], l=[-20, 0, -30], lr=1.0, l_at=[0, 0, 0], **legs(-14, -10, 11), wrist=[50, 0, 0])),
        (.48, 'easeInOutSine', dict(torso=[10, 4, 0], at=[0, -1.4, .4], body=1.04, l=[-138, 46, 0], lr=1.25, l_at=[-1, 0, -4])),
        (.72, 'easeInOutSine', dict(torso=[17, 2, 0], at=[0, -2.0, .4], body=.93, l=[-138, 26, -20], lr=1.25)),
        (.90, 'easeInOutSine', dict(torso=[9, 4, 0], at=[0, -1.0, .2], body=1.03, l=[-40, 6, -40], lr=1.0, l_at=[0, 0, 0])),
        (1.10, 'easeInOutSine', dict(GUARD_POSE, wrist=[0, 0, 0], **HOME)),
    ])
    a.sound(.2, 'puff').sound(.66, 'puff')
    return fought(a, both=True, clear='rl')


BOTH_UP = dict(hip=[-3, 0, 0], at=[0, .2, .4], torso=[-8, 0, 0], body=1.04, **two([-172, 0, -34], 1.15), **legs(6, -6, 9))


def b_salsas():
    """2.1 s (BossState.SALSAS, 42 t). A hand to each hip (0.15 s) and out with them; round once on his heel, both of them open, a bottle at the end of each arm (0.5 to 1.7); and both up
    by his ears: which?"""
    a = angry(B('salsas', 2.1, 'hold'))
    out = two([-16, 0, 78], 1.5)
    fa.poses(a, [
        (0, None, dict(GUARD_POSE, wrist=[0, 0, 0], **HOME)),
        (.16, 'easeOutQuad', dict(at=[0, -2.0, 0], torso=[14, 0, 0], body=.88, **two([22, 0, 14], .95), **legs(-14, -14, 11))),
        (.36, 'easeOutBack', dict(at=[0, .8, 0], torso=[-6, 0, 0], body=1.10, **two([-30, 0, 96], 1.45), **legs(4, -4, 9))),
        (.50, 'easeInQuad', dict(at=[0, -2.4, 0], torso=[10, 0, 0], body=.88, **out, **legs(-12, 10, 13))),
        (.90, 'easeInOutSine', dict(at=[0, -.6, 0], torso=[4, 0, 5], body=1.0, **two([-20, 0, 86], 1.55), **legs(14, -14, 12))),
        (1.30, 'easeInOutSine', dict(at=[0, -2.0, 0], torso=[8, 0, -5], body=.93, **two([-12, 0, 76], 1.55), **legs(-14, 14, 12))),
        (1.70, 'easeOutQuad', dict(at=[0, -1.6, 0], torso=[8, 0, 0], body=.90, **out, **legs(-6, 6, 12))),
        (1.92, 'easeOutBack', BOTH_UP),
        (2.10, 'easeInOutSine', dict(BOTH_UP, body=.98)),
    ], wrist=None)
    a.rot('root', [(0, [0, 0, 0]), (.36, [0, 24, 0], 'easeOutQuad'), (.50, [0, 0, 0], 'easeInQuad'), (1.70, [0, -360, 0]), (1.705, [0, 0, 0]), (2.1, [0, 0, 0])], 'lin')
    a.sound(.12, 'grunt').sound(.34, 'clank').sound(1.1, 'step').sound(1.72, 'step').sound(1.88, 'whoosh')
    return fought(a, both=True, clear='', weapon=None)


def called(name, up):
    """1.4 s (however long SalsaFloor.CALL gives it, 16 to 27 t). THAT one, as high as he can reach; the other behind his back; and he shakes till it goes."""
    a = angry(B(name, 1.4, 'hold'))
    m = lambda d: d if up == 'r' else dict({k: v for k, v in d.items() if k not in ('r', 'rr', 'l', 'lr', 'leg_r', 'leg_l', 'hip', 'torso', 'at')}, hip=[d['hip'][0], -d['hip'][1], -d['hip'][2]], torso=[d['torso'][0], -d['torso'][1], -d['torso'][2]],
              at=[-d['at'][0], *d['at'][1:]], r=[d['l'][0], -d['l'][1], -d['l'][2]], rr=d['lr'], l=[d['r'][0], -d['r'][1], -d['r'][2]], lr=d['rr'], leg_r=[d['leg_l'][0], 0, -d['leg_l'][2]], leg_l=[d['leg_r'][0], 0, -d['leg_r'][2]])
    dip = dict(hip=[6, 6, 4], at=[0, -2.6, 0], torso=[14, 8, 4], body=.84, r=[-60, 0, 20], rr=1.0, l=[-30, 0, -30], lr=1.0, leg_r=[-16, 0, 10], leg_l=[-12, 0, -10])
    high = dict(hip=[-5, 8, -5], at=[0, 2.2, 0], torso=[-8, 8, -7], body=1.08, r=[-176, 0, -20], rr=1.25, l=[36, 0, -40], lr=1.1, leg_r=[8, 0, 5], leg_l=[-14, 0, -8])
    fa.poses(a, [
        (0, None, m(dict(BOTH_UP, hip=[-3, 0, 0]))),
        (.09, 'easeOutQuad', m(dip)),
        (.22, 'easeOutBack', m(high)),
        (.60, 'easeInOutSine', m(dict(high, body=1.04, at=[0, 1.2, 0], torso=[-5, 8, -6]))),
        (1.0, 'easeInOutSine', m(dict(high, body=1.09, at=[0, 2.6, 0], torso=[-9, 8, -7]))),
        (1.4, 'easeInOutSine', m(dict(high, body=1.10, at=[0, 2.8, 0], torso=[-10, 8, -7]))),
    ], wrist=None)
    a.sound(.06, 'whoosh')
    return fought(a, 1.45, both=True, clear='', weapon=None)


def b_salsa_roja(): return called('salsa_roja', 'r')


def b_salsa_verde(): return called('salsa_verde', 'l')


def b_salsa_boil():
    """0.45 s (9 t). Up it goes: both fists down with it, off the ground a hand's breadth, and both up again. Again?"""
    a = angry(B('salsa_boil', .45, 'hold'))
    fa.poses(a, [
        (0, None, dict(hip=[8, 0, 0], at=[0, -2.6, 0], torso=[22, 0, 0], body=.80, **two([-40, 0, 44], 1.4), **legs(-22, -22, 14))),
        (.14, 'easeOutBack', dict(hip=[-4, 0, 0], at=[0, 2.4, 0], torso=[-10, 0, 0], body=1.14, **two([-60, 0, 100], 1.45), **legs(12, 12, 10))),
        (.30, 'easeInQuad', dict(at=[0, -1.4, 0], torso=[6, 0, 0], body=.90, **two([-150, 0, -40], 1.15), **legs(-8, 8, 10))),
        (.45, 'easeOutQuad', BOTH_UP),
    ], wrist=None)
    a.sound(0, 'step').sound(.3, 'step')
    return fought(a, both=True, clear='rl', weapon=None)


def b_salsas_fin():
    """0.9 s (18 t). Empty, the pair of them: over his shoulders."""
    a = angry(B('salsas_fin', .9, 'hold'))
    fa.poses(a, [
        (0, None, BOTH_UP),
        (.10, 'easeOutQuad', dict(at=[0, -1.0, -.6], torso=[10, 0, 0], body=.92, **two([-110, 0, 20], 1.1))),
        (.24, 'easeOutBack', dict(hip=[-6, 0, 0], at=[0, 1.0, .6], torso=[-16, 0, 0], body=1.08, **two([-218, 0, -20], 1.15))),
        (.50, 'easeInOutSine', dict(hip=[0, 0, 0], at=[0, -.4, 0], torso=[2, 0, 0], body=1.0, **two([-60, 0, 60], 1.1))),
        (.90, 'easeInOutSine', dict(GUARD_POSE, wrist=[0, 0, 0], **HOME)),
    ], wrist=None)
    a.sound(.18, 'whoosh').sound(.5, 'clank')
    return fought(a, both=True, clear='rl', weapon=None)


def b_brick():
    """1.8 s (BossState.BRICK, 36 t). At the van's window with a brick: leans in (0.3-1.0 s), wedges it
    on the gas pedal (1.0 s), steps back and slaps the door. The van goes for you on its own."""
    a = angry(B('brick', 1.8, 'hold'))
    a.vis('brick', False, [(0.15, True), (1.0, False)])
    a.rot('arm_l', [(0, [-20, 0, -24]), (0.3, [-60, 20, -10]), (0.9, [-100, 30, 0], 'easeInOutSine'),
                    (1.0, [-60, 20, 0], 'easeInExpo'), (1.3, [-20, 0, -30]), (1.8, [-20, 0, -24])], 'lin')
    stretch(a, 'arm_l', [(0, 1), (0.3, 1.2), (0.9, 1.8), (1.0, 1.4), (1.3, 1)])
    a.rot('arm_r', [(0, [-20, 0, 24]), (1.2, [-20, 0, 24]), (1.4, [-90, -40, 20], 'easeOutQuad'), (1.5, [-70, 20, 30]),
                    (1.8, [-20, 0, 24])], 'lin')
    a.rot('torso', [(0, [0, 0, 0]), (0.3, [10, 50, 0]), (0.9, [40, 60, 0], 'easeInOutSine'), (1.2, [0, 20, 0]),
                    (1.8, [0, 0, 0])], 'lin')
    a.sound(0.2, 'cloth').sound(1.0, 'thud').sound(1.45, 'slam').sound(1.5, 'chuckle')
    return fought(a, both=True, clear='', weapon=None)


# ---- the QTEs: he has you, held in front of him; the camera is on him and the world slows down
QTE_HOLD_R = [-100, -14, 6]


def qte_hold(name, prop=None, liquid=None):
    """1.0 s loop. Holding you up at arm's length in his right fist, glaring, the threat in his left."""
    a = angry(B(name, 1.0, True))
    a.rot('arm_r', [(0, QTE_HOLD_R), (0.5, [QTE_HOLD_R[0] - 4, -14, 6]), (1.0, QTE_HOLD_R)])
    stretch(a, 'arm_r', [(0, 1.6)])
    a.rot('torso', [(0, [-8, 0, 0]), (0.5, [-10, 0, 0]), (1.0, [-8, 0, 0])])
    if prop:
        a.scale(prop, [(0, SHOWN)], 'lin')
    if liquid:
        a.scale(liquid, [(0, SHOWN)], 'lin')
    return a


def b_qte_hold_cleaver():
    """1.0 s loop (QTE: La Última Cena). The cleaver raised high behind his head, trembling."""
    a = qte_hold('qte_hold_cleaver', 'cleaver_l')
    a.rot('arm_l', [(0, [-196, 20, -30]), (0.5, [-200, 20, -30]), (1.0, [-196, 20, -30])])
    stretch(a, 'arm_l', [(0, 1.3)])
    return a


def b_qte_hold_bottle():
    """1.0 s loop (QTE: Last Call). The handle tipped toward your mouth, sloshing."""
    a = qte_hold('qte_hold_bottle', 'handle', 'handle_liquid')
    a.rot('arm_l', [(0, [-110, 30, -10]), (0.5, [-116, 28, -10]), (1.0, [-110, 30, -10])])
    stretch(a, 'arm_l', [(0, 1.5)])
    a.rot('handle', [(0, [-60, 0, 0]), (0.5, [-70, 0, 0]), (1.0, [-60, 0, 0])])
    return a


def b_qte_hold_suplex():
    """1.0 s loop (QTE: La Papa Suplex). Both fists under you, lifted to his chest, knees bent."""
    a = qte_hold('qte_hold_suplex')
    a.rot('arm_l', [(0, [-100, 14, -6]), (0.5, [-104, 14, -6]), (1.0, [-100, 14, -6])])
    stretch(a, 'arm_l', [(0, 1.6)])
    a.pos('root', [(0, [0, -2, 0]), (0.5, [0, -2.5, 0]), (1.0, [0, -2, 0])])
    for leg, s in (('leg_r', 1), ('leg_l', -1)):
        a.rot(leg, [(0, [-30 * s, 0, 10 * s])], 'lin')
    return a


def b_qte_fail_cleaver():
    """2.0 s (QTE failed: La Última Cena). The cleaver comes down on you (1.2 s), hard."""
    a = angry(B('qte_fail_cleaver', 2.0, 'hold'))
    a.scale('cleaver_l', [(0, SHOWN)], 'lin')
    a.rot('arm_r', [(0, QTE_HOLD_R), (1.3, QTE_HOLD_R), (1.5, [-40, 0, 30], 'easeOutQuad'), (2.0, [-20, 0, 24])], 'lin')
    stretch(a, 'arm_r', [(0, 1.6), (1.3, 1.6), (1.5, 1)])
    a.rot('arm_l', [(0, [-196, 20, -30]), (1.0, [-210, 20, -30], 'easeInOutSine'), (1.2, [-80, 10, -10], 'easeInExpo'),
                    (1.5, [-60, 0, -20]), (2.0, [-20, 0, -24])], 'lin')
    stretch(a, 'arm_l', [(0, 1.3), (1.0, 1.4), (1.2, 1.9, 'easeInExpo'), (1.6, 1)])
    a.rot('torso', [(0, [-8, 0, 0]), (1.0, [-24, 0, 0]), (1.2, [30, 0, 0], 'easeInExpo'), (2.0, [0, 0, 0])], 'lin')
    a.sound(0.9, 'roar_small').sound(1.18, 'swing').sound(1.2, 'chop')
    return a


def b_qte_fail_bottle():
    """2.0 s (QTE failed: Last Call). The handle jammed in your mouth and emptied (0.4-1.3 s), then a
    headbutt sends you off (1.4 s)."""
    a = angry(B('qte_fail_bottle', 2.0, 'hold'))
    a.vis('handle', True, [(1.35, False)])
    a.scale('handle_liquid', [(0, SHOWN), (0.4, SHOWN), (1.3, [1, 0, 1])], 'lin')
    a.rot('arm_r', [(0, QTE_HOLD_R), (1.4, QTE_HOLD_R), (1.6, [-40, 0, 30]), (2.0, [-20, 0, 24])], 'lin')
    stretch(a, 'arm_r', [(0, 1.6), (1.4, 1.6), (1.6, 1)])
    a.rot('arm_l', [(0, [-110, 30, -10]), (0.4, [-120, 20, 0], 'easeOutQuad'), (1.3, [-120, 20, 0]), (1.5, [-20, 0, -40]),
                    (2.0, [-20, 0, -24])], 'lin')
    stretch(a, 'arm_l', [(0, 1.5), (0.4, 1.7), (1.3, 1.7), (1.5, 1)])
    a.rot('handle', [(0, [-60, 0, 0]), (0.4, [-110, 0, 0]), (1.3, [-110, 0, 0])], 'lin')
    a.rot('torso', [(0, [-8, 0, 0]), (1.3, [-20, 0, 0]), (1.4, [30, 0, 0], 'easeInExpo'), (2.0, [0, 0, 0])], 'lin')
    for i in range(4):
        a.sound(round(0.5 + 0.22 * i, 2), 'glug')
    a.sound(1.38, 'thud').sound(1.5, 'chuckle')
    return a


def b_qte_fail_suplex():
    """2.0 s (QTE failed: La Papa Suplex). Up over his head (0.3-0.9 s), and he falls back with you,
    driving you into the floor behind him (1.2 s)."""
    a = angry(B('qte_fail_suplex', 2.0, 'hold'))
    for arm, s in (('arm_r', 1), ('arm_l', -1)):
        a.rot(arm, [(0, [-100, -14 * s, 6 * s]), (0.6, [-180, 0, 10 * s], 'easeInOutSine'), (0.9, [-200, 0, 10 * s]),
                    (1.2, [-220, 0, 10 * s], 'easeInExpo'), (1.6, [-200, 0, 10 * s]), (2.0, [-20, 0, 24 * s], 'easeInOutSine')], 'lin')
        stretch(a, arm, [(0, 1.6), (0.6, 1.5), (1.2, 1.6), (2.0, 1)])
    a.rot('root', [(0, [0, 0, 0]), (0.9, [-10, 0, 0]), (1.2, [-80, 0, 0], 'easeInExpo'), (1.6, [-80, 0, 0]),
                   (2.0, [0, 0, 0], 'easeInOutSine')], 'lin')
    a.pos('root', [(0, [0, -2, 0]), (0.6, [0, 0, 0]), (1.2, [0, -4, 4], 'easeInExpo'), (1.6, [0, -4, 4]), (2.0, [0, 0, 0])], 'lin')
    a.sound(0.4, 'grunt').sound(0.9, 'roar_small').sound(1.2, 'slam')
    return a


def b_qte_broken():
    """4.0 s (BossState.QTE_BROKEN, 80 t). You broke free: he goes over backwards (0.3 s), flat on his
    back seeing stars, legs kicking (wide open, he takes double damage), and only gets up at 3.3 s."""
    a = B('qte_broken', 4.0, 'hold')
    a.rot('root', [(0, [0, 0, 0]), (0.3, [-90, 0, 0], 'easeOutBounce'), (3.2, [-90, 0, 0]), (3.6, [-30, 0, 0], 'easeInOutSine'),
                   (4.0, [0, 0, 0])], 'lin')
    a.pos('root', [(0, [0, 0, 0]), (0.3, [0, -6, 6], 'easeOutBounce'), (3.2, [0, -6, 6]), (4.0, [0, 0, 0], 'easeInOutSine')], 'lin')
    for arm, s in (('arm_r', 1), ('arm_l', -1)):
        a.rot(arm, [(0, [-100, 0, 30 * s]), (0.3, [-20, 0, 80 * s]), (1.5, [-30, 0, 90 * s]), (3.2, [-20, 0, 80 * s]),
                    (4.0, [-20, 0, 24 * s])])
    for leg, s in (('leg_r', 1), ('leg_l', -1)):
        a.rot(leg, [(round(0.3 + 0.25 * i, 2), [(-40 if (i + (s > 0)) % 2 else -10), 0, 10 * s]) for i in range(12)]
              + [(4.0, [0, 0, 0])])
    for brow, s in (('brow_r', 1), ('brow_l', -1)):
        a.pos(brow, [(0, [0, 1.2, 0]), (4.0, [0, 0.8, 0])])
        a.rot(brow, [(0, [0, 0, -14 * s]), (4.0, [0, 0, -8 * s])])
    a.scale('sweat', [(0, SHOWN)], 'lin')
    a.sound(0.0, 'yelp').sound(0.3, 'thud').sound(1.2, 'grunt').sound(3.4, 'grunt')
    return a


# ---- phase two: potato attacks
def b_p2_fry_volley():
    """3.0 s (P2_FRY_VOLLEY, 60 t). He plucks them off his own wings, right, left, right (0.3 to 0.9 s), each hung in the air with a flick; then both arms thrown at you (1.0 s), and a jab after
    each one that goes (to 2.2 s)."""
    a = angry(B('p2_fry_volley', 3.0, 'hold'))
    rows = [(0, None, dict(GUARD_POSE, wrist=[0, 0, 0], **{k: v for k, v in HOME.items() if k not in GUARD_POSE}))]
    for i, t in enumerate((.26, .46, .66)):
        k = 1 if i % 2 == 0 else -1
        me, you = ('r', 'l') if k > 0 else ('l', 'r')
        rows.append((t, 'easeOutQuad', dict(hip=[-4, 12 * k, 4 * k], at=[0, .5, 1.0], torso=[-10, 18 * k, 5 * k], body=1.03, leg_r=[12, 0, 8], leg_l=[4, 0, -8], **{me: [-30, 0, 128 * k], me + 'r': 1.3, you: [-84, 0, -50 * k], you + 'r': 1.45})))
    rows += [(.90, 'easeInOutSine', dict(hip=[-10, 0, 0], at=[0, 1.0, 2.2], torso=[-22, 0, 0], body=1.10, **two([-150, 0, 70], 1.25), leg_r=[22, 0, 10], leg_l=[8, 0, -10])),
             (1.00, 'strike', dict(hip=[10, 0, 0], at=[0, -.8, -2.6], torso=[20, 0, 0], body=.94, **two([-86, -8, 14], 1.75), leg_r=[-10, 0, 9], leg_l=[28, 0, -9]))]
    for i in range(6):
        k, t = (1 if i % 2 == 0 else -1), 1.16 + .2 * i
        rows.append((round(t, 2), 'easeOutQuad', dict(hip=[8, -7 * k, 2 * k], at=[0, -.4, -2.2], torso=[15, -12 * k, 2 * k], body=1.0, r=[-90, -8, 10] if k > 0 else [-66, 8, 34], rr=1.9 if k > 0 else 1.25,
                                                      l=[-90, 8, -10] if k < 0 else [-66, -8, -34], lr=1.9 if k < 0 else 1.25)))
    rows += [(2.5, 'easeInOutSine', dict(hip=[0, 0, 0], at=[0, 0, 0], torso=[2, 0, 0], **two([-40, 0, 44], 1.1))), (3.0, 'easeInOutSine', dict(GUARD_POSE, wrist=[0, 0, 0], **{k: v for k, v in HOME.items() if k not in GUARD_POSE}))]
    fa.poses(a, rows, wrist=None)
    a.sound(.26, 'tell').sound(.96, 'roar_small')
    return fought(a, 1.0, both=True, clear='rl', weapon=None)


def b_p2_mash_slam():
    """2.5 s (P2_MASH, 50 t). Up on his toes, both fists over his head, and down with all of him (0.8 s): flat as a pancake, and it springs him up again; and again, from higher (1.6 s). Each sends a
    ring of mash rolling out: jump it."""
    a = angry(B('p2_mash_slam', 2.5, 'hold'))
    up = dict(hip=[-10, 0, 0], at=[0, 2.6, .8], torso=[-24, 0, 0], body=1.18, **two([-190, 0, 12], 1.45), leg_r=[14, 0, 6], leg_l=[14, 0, -6], **HOME)
    down = dict(hip=[14, 0, 0], at=[0, -3.4, -2.2], torso=[36, 0, 0], body=.72, **two([-58, 0, 10], 1.75), leg_r=[-30, 0, 16], leg_l=[-30, 0, -16])
    fa.poses(a, [(0, None, dict(GUARD_POSE, wrist=[0, 0, 0], **{k: v for k, v in HOME.items() if k not in GUARD_POSE})), (.26, 'easeOutQuad', dict(hip=[6, 0, 0], at=[0, -2.8, 0], torso=[16, 0, 0], body=.86, **two([20, 0, 34], 1.1), leg_r=[-18, 0, 11], leg_l=[-18, 0, -11])),
                 (.56, 'easeOutBack', up), (.68, 'easeInOutSine', dict(up, torso=[-28, 0, 0])), (.80, 'strike', down), (.90, 'easeOutQuad', dict(down, body=.88, at=[0, -2.4, -2.0])),
                 (1.28, 'easeOutBack', dict(up, at=[0, 4.8, .8], body=1.24)), (1.46, 'easeInOutSine', dict(up, at=[0, 5.2, 1.0], torso=[-30, 0, 0])), (1.60, 'strike', dict(down, body=.66, at=[0, -4.0, -2.4])),
                 (1.72, 'easeOutQuad', dict(down, body=.88, at=[0, -2.6, -2.0])), (2.0, 'easeInOutSine', dict(down, body=.94, at=[0, -2.0, -1.4], torso=[26, 0, 0])), (2.5, 'easeInOutSine', dict(GUARD_POSE, wrist=[0, 0, 0], **{k: v for k, v in HOME.items() if k not in GUARD_POSE}))], wrist=None)
    a.sound(.3, 'tell_heavy').sound(.8, 'slam').sound(1.6, 'slam')
    return fought(a, .8, 1.6, both=True, clear='rl', weapon=None)


def b_p2_tot_throw():
    """2.0 s (P2_TOT, 40 t). A tater tot the size of his head, fetched from behind him (0.2 s), and wound up like a pitcher: his left knee up to his chest (0.7 s), and over the top (1.1 s), his back leg
    coming off the ground after it."""
    a = angry(B('p2_tot_throw', 2.0, 'hold'))
    a.vis('tot', False, [(.2, True), (1.12, False)])
    fa.poses(a, [(0, None, dict(GUARD_POSE, wrist=[0, 0, 0], **{k: v for k, v in HOME.items() if k not in GUARD_POSE})), (.30, 'easeOutQuad', dict(hip=[0, 14, 0], at=[0, -1.2, .8], torso=[4, 18, 0], body=.95, r=[-50, 0, 44], rr=1.1, l=[-70, 10, -20], lr=1.1)),
                 (.70, 'easeInOutSine', dict(hip=[-10, 22, 8], at=[.6, .4, 2.4], torso=[-18, 28, 8], body=1.06, r=[-150, 20, 58], rr=1.25, l=[-96, 8, -16], lr=1.45, leg_r=[10, 0, 6], leg_l=[-74, 0, -4])),
                 (.94, 'easeInOutSine', dict(hip=[-14, 26, 9], at=[.7, .2, 2.8], torso=[-24, 32, 9], r=[-196, 18, 40], rr=1.3)),
                 (1.10, 'strike', dict(hip=[16, -14, -5], at=[-.5, -1.4, -3.6], torso=[28, -26, -6], body=.94, r=[-78, -14, 6], rr=1.8, l=[24, 0, -58], lr=1.05, leg_r=[46, 0, 8], leg_l=[-22, 0, -8])),
                 (1.26, 'easeOutQuad', dict(hip=[22, -20, -7], at=[-.8, -1.8, -3.4], torso=[30, -32, -8], r=[-52, -44, 0], rr=1.4, leg_r=[58, 0, 8])),
                 (1.60, 'easeInOutSine', dict(hip=[8, -8, -3], at=[0, -1.4, -1], torso=[14, -10, -2], body=.97, r=[-44, 0, 20], rr=1.1, l=[-10, 0, -40], leg_r=[6, 0, 8], leg_l=[-4, 0, -8])), (2.0, 'easeInOutSine', dict(GUARD_POSE, wrist=[0, 0, 0], **{k: v for k, v in HOME.items() if k not in GUARD_POSE}))], wrist=None)
    a.sound(.66, 'tell').sound(.9, 'grunt').sound(1.06, 'swing')
    return fought(a, 1.1, both=True, clear='rl', weapon=None)


def b_p2_stomp():
    """1.8 s (P2_SNARE, 36 t). Like a wrestler of sumo: over onto his left, his right leg out and up at the side as high as it goes (0.5 s), and down through the floor (0.7 s); he screws it in, and his
    hands come up out of the ground with what he has planted (1.2 s)."""
    a = angry(B('p2_stomp', 1.8, 'hold'))
    fa.poses(a, [(0, None, dict(GUARD_POSE, wrist=[0, 0, 0], **{k: v for k, v in HOME.items() if k not in GUARD_POSE})), (.24, 'easeOutQuad', dict(hip=[4, 0, 6], at=[-1.2, -2.0, 0], torso=[10, 0, 4], body=.92, **two([-30, 0, 34], 1.05), leg_r=[-6, 0, 12], leg_l=[-6, 0, -12])),
                 (.52, 'easeOutBack', dict(hip=[-4, 0, 26], at=[-2.6, 1.4, 0], torso=[-8, 0, 8], body=1.08, r=[-40, 0, 104], rr=1.4, l=[-30, 0, -70], lr=1.3, leg_r=[-24, 0, 66], leg_l=[0, 0, -26])),
                 (.60, 'easeInOutSine', dict(hip=[-5, 0, 28], leg_r=[-26, 0, 70])),
                 (.70, 'strike', dict(hip=[10, 0, -5], at=[.6, -3.2, -1.2], torso=[24, 0, -4], body=.78, **two([-20, 0, 52], 1.2), leg_r=[-34, 0, 20], leg_l=[-10, 0, -16])),
                 (.84, 'easeOutQuad', dict(at=[.6, -2.4, -1.0], body=.92, torso=[22, 0, -3], **two([-34, 0, 20], 1.5))),
                 (1.20, 'easeOutBack', dict(hip=[-6, 0, 0], at=[0, .8, .6], torso=[-14, 0, 0], body=1.10, **two([-128, 0, 34], 1.4), leg_r=[6, 0, 9], leg_l=[6, 0, -9])),
                 (1.44, 'easeInOutSine', dict(torso=[-11, 0, 0], body=1.05)), (1.80, 'easeInOutSine', dict(GUARD_POSE, wrist=[0, 0, 0], **{k: v for k, v in HOME.items() if k not in GUARD_POSE}))], wrist=None)
    a.sound(.34, 'tell').sound(.7, 'slam').sound(1.6, 'sprout')
    return fought(a, .7, both=True, clear='rl', weapon=None)


def b_p2_gravity():
    """9.0 s (P2_GRAVITY, 180 t: El Gran Meteoro). Up over the middle of the sand, arms flung up to call it
    down (0.4 s), then clawing at the sky, dragging it lower as the pull drags everyone in (1.0-6.6 s), a last
    heave back (6.6-7.0) and both arms brought down (7.0 s): it falls; he lands the pose as it hits (7.5)."""
    a = angry(B('p2_gravity', 9.0, 'hold'))
    for arm, s in (('arm_r', 1), ('arm_l', -1)):
        a.rot(arm, [(0, [-20, 0, 24 * s]), (0.4, [-170, 0, 40 * s], 'easeOutBack')]
              + [(round(0.6 + 0.2 * i, 2), [-170 + (8 if i % 2 else -8), 0, 40 * s + (6 if i % 2 else 0)]) for i in range(30)]
              + [(6.6, [-170, 0, 40 * s]), (7.0, [-205, 0, 20 * s], 'easeInOutSine'), (7.2, [-40, 0, 20 * s], 'easeInExpo'),
                 (7.6, [-60, 0, 70 * s], 'easeOutBack'), (9.0, [-40, 0, 50 * s])], 'lin')
        stretch(a, arm, [(0, 1), (0.4, 1.5), (6.6, 1.6), (7.0, 1.7), (7.2, 1.9, 'easeInExpo'), (7.6, 1.4), (9.0, 1.1)])
    a.rot('torso', [(0, [0, 0, 0]), (0.4, [-26, 0, 0])] + [(round(0.6 + 0.4 * i, 2), [-26, 0, 4 if i % 2 else -4]) for i in range(15)]
          + [(6.6, [-26, 0, 0]), (7.0, [-34, 0, 0]), (7.2, [32, 0, 0], 'easeInExpo'), (7.6, [-10, 0, 0], 'easeOutBack'), (9.0, [0, 0, 0])], 'lin')
    a.scale('body', [(0, [1, 1, 1]), (7.0, [1.06, 1.06, 1.06]), (7.2, [0.9, 1.2, 0.9], 'easeInExpo'), (7.6, [1.08, 0.94, 1.08]),
                     (9.0, [1, 1, 1])], 'lin')
    a.sound(0.3, 'roar').sound(1.0, 'rumble').sound(2.5, 'rumble').sound(4.0, 'rumble').sound(5.5, 'rumble').sound(7.2, 'slam')
    return a


def b_corrida():
    """4.0 s, round and round (BossState.CORRIDA). The matador: side on to you, up on his toes, chest out, the cape (client/Held) held out in his right, his left behind his back; every two
    seconds he sweeps it past himself and stamps."""
    a = angry(B('corrida', 4.0, True))
    proud = dict(hip=[-5, 9, 0], at=[0, 1.2, 0], torso=[-9, 6, 4], body=1.08, r=[-78, 0, 62], rr=1.35, r_at=[0, 0, 0], l=[34, 0, -14], lr=1.0, l_at=[0, 0, 0], leg_r=[-10, 0, 5], leg_l=[8, 0, -4], wrist=[0, 0, 0])
    low = dict(proud, at=[0, -.4, 0], torso=[-6, 4, 2], r=[-66, 0, 66], body=1.02)
    sweep = dict(proud, hip=[-4, -22, -5], torso=[-10, -26, -6], r=[-88, -26, 24], rr=1.55, r_at=[1, 0, -5], leg_r=[-26, 0, 6], leg_l=[18, 0, -6])
    fa.poses(a, [(0, None, proud), (.5, 'easeInOutSine', low), (1.0, 'easeInOutSine', proud), (1.4, 'easeInOutSine', low), (1.75, 'easeInOutSine', sweep), (2.0, 'easeInOutSine', dict(sweep, at=[0, .2, 0])),
                 (2.5, 'easeInOutSine', proud), (3.0, 'easeInOutSine', low), (3.5, 'easeInOutSine', dict(proud, torso=[-12, 7, 5], body=1.12)), (4.0, 'easeInOutSine', proud)], wrist=None)
    a.sound(1.6, 'cloth').sound(2.0, 'step')
    return fought(a, both=True, clear='rl', weapon=None)


def b_molcajete():
    """2.0 s, round and round (BossState.MOLCAJETE). On top of the pestle, both hands on it between his knees, putting his whole back into the turn of it."""
    a = angry(B('molcajete', 2.0, True))
    rows = []
    for i in range(5):
        c, q = [(0, 1), (1, 0), (0, -1), (-1, 0), (0, 1)][i]
        rows.append((.5 * i, None if i == 0 else 'easeInOutSine', dict(hip=[10 * q + 6, 0, -10 * c], at=[2.2 * c, -3.4 - .5 * abs(c), -1.6 * q], torso=[24 + 8 * q, 0, -8 * c], body=.92 + .04 * abs(c), **two([-46 - 8 * q, -10, 10], 1.6),
                                                                 leg_r=[-52, 0, 26], leg_l=[-52, 0, -26], wrist=[0, 0, 0], **HOME)))
    fa.poses(a, rows, wrist=None)
    return fought(a, both=True, clear='rl', weapon=None)


def b_lluvia_sal():
    """6.1 s (BossState.LLUVIA_SAL, 122 t; the light at 4.8 s). Up there, his arms thrown up at the shaker, shaking it down with both (0.5 to 2.6 s); then he takes it all into his chest, curling
    round it (2.7 to 4.6 s), and lets it go: everything flung out (4.8 s)."""
    a = angry(B('lluvia_sal', 6.1, 'hold'))
    up = dict(hip=[-6, 0, 0], at=[0, 0, 0], torso=[-18, 0, 0], body=1.06, **two([-176, 0, 22], 1.5), leg_r=[14, 0, 8], leg_l=[6, 0, -8], wrist=[0, 0, 0], **HOME)
    rows = [(0, None, dict(GUARD_POSE, wrist=[0, 0, 0], **{k: v for k, v in HOME.items() if k not in GUARD_POSE})), (.34, 'easeOutBack', up)]
    for i in range(9):
        k = 1 if i % 2 else -1
        rows.append((round(.55 + .23 * i, 2), 'easeInOutSine', dict(up, at=[0, .9 * k, 0], torso=[-18 + 5 * k, 0, 4 * k], body=1.06 - .05 * k, **two([-176 + 16 * k, 0, 22 + 5 * k], 1.5 - .14 * k))))
    ball = dict(hip=[10, 0, 0], at=[0, -1.4, 0], torso=[26, 0, 0], body=.88, **two([-70, -34, 0], 1.05), r_at=[1, 0, -5], l_at=[-1, 0, -5], leg_r=[-46, 0, 8], leg_l=[-38, 0, -8])
    rows += [(3.0, 'easeInOutSine', ball)] + [(round(3.2 + .2 * i, 2), 'easeInOutSine', dict(ball, body=.88 - .012 * i + (.03 if i % 2 else 0), torso=[26 + i, 0, 1.5 if i % 2 else -1.5])) for i in range(8)]
    rows += [(4.80, 'strike', dict(hip=[-10, 0, 0], at=[0, 1.6, 0], torso=[-30, 0, 0], body=1.24, **two([-60, 0, 96], 2.0), r_at=[0, 0, 0], l_at=[0, 0, 0], leg_r=[16, 0, 24], leg_l=[16, 0, -24])),
             (5.05, 'easeOutQuad', dict(torso=[-24, 0, 0], body=1.12, **two([-52, 0, 90], 1.6))), (5.6, 'easeInOutSine', dict(hip=[4, 0, 0], at=[0, -.6, 0], torso=[8, 0, 0], body=.98, **two([-30, 0, 52], 1.2), leg_r=[4, 0, 9], leg_l=[8, 0, -9])),
             (6.1, 'easeInOutSine', dict(GUARD_POSE, wrist=[0, 0, 0], **{k: v for k, v in HOME.items() if k not in GUARD_POSE}))]
    fa.poses(a, rows, wrist=None)
    a.sound(2.7, 'tell_heavy').sound(4.6, 'roar_small')
    return fought(a, 4.8, both=True, clear='rl', weapon=None)


def b_banderillas():
    """7.4 s (BossState.BANDERILLAS, 148 t). Out of the air: a throw every 0.4 s from 0.7 s, right and left by turns, each from right behind his head; then, arms folded behind him, he hangs there
    and looks at them (3.5 s); a finger out for each as it goes (4.4 to 6.8 s)."""
    a = angry(B('banderillas', 7.4, 'hold'))
    rows = [(0, None, dict(GUARD_POSE, wrist=[0, 0, 0], **{k: v for k, v in HOME.items() if k not in GUARD_POSE}))]
    for i in range(7):
        t, k = .7 + .4 * i, 1 if i % 2 == 0 else -1
        back, out, rest = [-196, 0, 30 * k], [-64, -10 * k, 6 * k], [18, 0, -40 * k]
        me, you = ('r', 'l') if k > 0 else ('l', 'r')
        rows.append((round(t - .14, 2), 'easeInOutSine', dict(hip=[-10, 16 * k, 5 * k], at=[0, .8, 1.6], torso=[-20, 22 * k, 6 * k], body=1.05, leg_r=[20, 0, 9], leg_l=[-12, 0, -9], **{me: back, me + 'r': 1.4, you: [-70, 0, -14 * k], you + 'r': 1.2})))
        rows.append((round(t, 2), 'strike', dict(hip=[14, -12 * k, -4 * k], at=[0, -.8, -2.2], torso=[26, -22 * k, -5 * k], body=.95, leg_r=[-24, 0, 7], leg_l=[26, 0, -7], **{me: out, me + 'r': 1.9, you: rest, you + 'r': 1.0})))
        a.sound(round(t - .04, 2), 'swing')
    hang = dict(hip=[-4, 0, 0], at=[0, 0, 0], torso=[2, 0, 0], body=1.04, r=[24, 0, 16], rr=1.0, l=[24, 0, -16], lr=1.0, leg_r=[10, 0, 6], leg_l=[2, 0, -6])
    rows.append((3.6, 'easeInOutSine', hang))
    rows.append((4.1, 'easeInOutSine', dict(hang, at=[0, .7, 0])))
    for i in range(7):
        t = 4.4 + .4 * i
        rows.append((round(t - .1, 2), 'easeInOutSine', dict(hang, r=[-70, 0, 10], rr=1.15, torso=[-2, 6, 0], at=[0, .3, 0])))
        rows.append((round(t, 2), 'easeOutBack', dict(hang, r=[-88, -4, 4], rr=1.6, torso=[6, -6, 0], at=[0, -.2, 0])))
    rows += [(7.0, 'easeInOutSine', hang), (7.4, 'easeInOutSine', dict(GUARD_POSE, wrist=[0, 0, 0], **{k: v for k, v in HOME.items() if k not in GUARD_POSE}))]
    fa.poses(a, rows, wrist=None)
    a.sound(.3, 'tell')
    return fought(a, *[round(.7 + .4 * i, 2) for i in range(7)], both=True, clear='rl', weapon=None)


def b_remolino():
    """5.7 s (BossState.REMOLINO, 114 t). Wound up tight the wrong way (0.9 s); then round, faster and faster, his arms straight out and leaning into it, up on one toe; and slower (5.2 s), wobbling."""
    a = angry(B('remolino', 5.7, 'hold'))
    rows = [(0, None, dict(GUARD_POSE, wrist=[0, 0, 0], **{k: v for k, v in HOME.items() if k not in GUARD_POSE})),
            (.40, 'easeOutQuad', dict(hip=[4, -40, 0], at=[0, -2.4, 0], torso=[10, -46, 0], body=.88, **two([-60, 0, 66], 1.1), leg_r=[-16, 0, 12], leg_l=[16, 0, -12], **HOME)),
            (.84, 'easeInOutSine', dict(hip=[5, -58, 0], at=[0, -3.0, 0], torso=[12, -56, 0], body=.84))]
    turn, n = -58.0, 0
    t = 1.0
    while t < 5.15:
        rate = 1400 * min(1, (t - .84) / 1.2) if t < 4.8 else 700             # degrees a second
        turn += rate * .1
        n += 1
        rows.append((round(t, 2), None, dict(hip=[9 if n % 2 else 5, round(turn, 1), 3 if n % 2 else -3], at=[0, .6 if n % 2 else 0, 0], torso=[-6, 14, 0], body=[1.06, .98, 1.06], **two([-88, 0, 88], 1.75), leg_r=[4, 0, 5], leg_l=[-38, 0, -6])))
        t += .1
    end = 360 * round(turn / 360 + .6)
    rows += [(5.7, 'easeOutQuad', dict(hip=[-6, end, 8], at=[0, -1, 0], torso=[4, 0, 6], body=1.0, **two([-30, 0, 60], 1.2), leg_r=[-10, 0, 12], leg_l=[12, 0, -12]))]
    fa.poses(a, rows, wrist=None)
    a.sound(.5, 'tell_heavy').sound(.9, 'roar_small')
    return fought(a, both=True, clear='rl', weapon=None)


def b_rallador():
    """3.4 s (BossState.RALLADOR, 68 t). The grater (client/Held) by its handle: across from his right (0.75 s), back from his left (1.45 s), and up over his head, held there (1.9 to 2.3 s), and down
    (2.4 s), dragged back toward him with his whole weight on it."""
    a = angry(B('rallador', 3.4, 'hold'))
    fa.poses(a, [
        (0, None, dict(GUARD_POSE, wrist=[0, 0, 0], **{k: v for k, v in HOME.items() if k not in GUARD_POSE})),
        (.30, 'easeOutQuad', dict(hip=[-4, 16, 6], at=[.9, -1.2, 1.6], torso=[-8, 24, 8], r=[-86, 30, 96], rr=1.2, l=[-80, 14, -16], lr=1.2, leg_r=[18, 0, 12], leg_l=[-22, 0, -6], body=.96)),
        (.62, 'easeInOutSine', dict(hip=[-6, 22, 8], at=[1.3, -1.8, 2.2], torso=[-10, 30, 10], r=[-88, 34, 104])),
        (.75, 'strike', dict(hip=[7, -14, -5], at=[-.6, -1.0, -3.0], torso=[14, -22, -6], r=[-80, -24, 6], r_at=[1, 0, -7], rr=1.5, l=[10, 0, -60], lr=1.1, leg_r=[-30, 0, 5], leg_l=[24, 0, -12], body=1.06)),
        (.90, 'easeOutQuad', dict(hip=[8, -24, -8], torso=[15, -34, -9], r=[-76, -62, 0], r_at=[3, 0, -9], rr=1.35)),
        (1.30, 'easeInOutSine', dict(hip=[6, -27, -9], at=[-1.6, -2.4, -1.4], torso=[17, -36, -11], r=[-70, -70, 0], leg_r=[-24, 0, 3], leg_l=[30, 0, -8], body=.92)),
        (1.45, 'strike', dict(hip=[-2, 16, 5], at=[.6, -.4, -2.6], torso=[2, 26, 8], r=[-84, 16, 78], r_at=[-1, 0, -3], rr=1.6, l=[-60, 0, -30], leg_r=[14, 0, 10], leg_l=[-28, 0, -6], body=1.06)),
        (1.62, 'easeOutQuad', dict(hip=[-3, 22, 7], torso=[0, 32, 10], r=[-84, 26, 104], rr=1.35)),
        (1.95, 'easeInOutSine', dict(hip=[-10, 0, 0], at=[0, 1.6, 1.8], torso=[-22, 0, 0], body=1.14, **two([-186, 0, 10], 1.3), r_at=[0, 0, 0], leg_r=[14, 0, 7], leg_l=[14, 0, -7])),
        (2.26, 'easeInOutSine', dict(hip=[-13, 0, 0], at=[0, 2.2, 2.6], torso=[-28, 0, 0])),
        (2.40, 'strike', dict(hip=[20, 0, 0], at=[0, -2.4, -3.4], torso=[36, 0, 0], body=.78, **two([-130, 0, 6], 1.5), leg_r=[-34, 0, 12], leg_l=[-20, 0, -12])),
        (2.80, 'easeInOutSine', dict(hip=[14, 0, 0], at=[0, -2.8, -.8], torso=[30, 0, 0], body=.88, **two([-114, 0, 8], 1.2))),
        (3.10, 'easeInOutSine', dict(hip=[4, 0, 0], at=[0, -1, 0], torso=[10, 0, 0], body=1.0)),
        (3.40, 'easeInOutSine', dict(GUARD_POSE, wrist=[0, 0, 0], **{k: v for k, v in HOME.items() if k not in GUARD_POSE})),
    ], wrist=None)
    a.sound(.45, 'tell').sound(.7, 'swing').sound(1.2, 'tell').sound(1.4, 'swing').sound(1.98, 'tell_heavy').sound(2.36, 'swing')
    return fought(a, .75, 1.45, 2.4, both=True, clear='rl', weapon=None)


def b_mareado():
    """3.5 s (BossState.MAREADO, 70 t). Everything is going round but him: reeling in a circle, his arms after him, a foot out to catch it and then the other, down on his seat (1.7 s), his head still
    going; and up."""
    a = B('mareado', 3.5, 'hold')
    def reel(k, deep=1.0): return dict(hip=[-10 * math.cos(k) * deep, 0, 16 * math.sin(k) * deep], at=[2.4 * math.sin(k), -.8, 2 * math.cos(k)], torso=[10 * math.cos(k + .8) * deep, 10 * math.sin(k), 12 * math.sin(k + .8) * deep])
    seat = dict(hip=[-14, 0, 0], at=[0, -5.4, 2], body=.92, leg_r=[-78, 0, 18], leg_l=[-78, 0, -18], **two([14, 0, 34], 1.3))
    rows = [(0, None, dict(reel(0), body=1.0, **two([-50, 0, 70], 1.2), leg_r=[-10, 0, 14], leg_l=[14, 0, -10], wrist=[0, 0, 0], **HOME))]
    for i in range(1, 6):
        s = 1 if i % 2 else -1
        rows.append((round(.28 * i, 2), 'easeInOutSine', dict(reel(i * 1.35), body=1.03 if i % 2 else .97, r=[-40 - 40 * s, 0, 66 + 20 * s], l=[-40 + 40 * s, 0, -66 + 20 * s], leg_r=[-24 * s, 0, 14], leg_l=[24 * s, 0, -14])))
    rows += [(1.70, 'easeInQuad', dict(seat, torso=[10, 0, 0])), (1.82, 'easeOutQuad', dict(seat, body=1.06, torso=[4, 0, 6]))]
    rows += [(round(2.1 + .25 * i, 2), 'easeInOutSine', dict(seat, torso=[8 * math.cos(1.6 * i), 0, 11 * math.sin(1.6 * i)])) for i in range(4)]
    rows += [(3.15, 'easeInOutSine', dict(hip=[16, 0, 0], at=[0, -2.6, 0], torso=[22, 0, 0], body=.92, **two([-50, 0, 12], 1.3), leg_r=[-30, 0, 9], leg_l=[-16, 0, -9])),
             (3.50, 'easeInOutSine', dict(GUARD_POSE, wrist=[0, 0, 0], **{k: v for k, v in HOME.items() if k not in GUARD_POSE}))]
    fa.poses(a, rows, wrist=None)
    for brow, k in (('brow_r', 1), ('brow_l', -1)):
        a.pos(brow, [(0, [0, 1.0, 0]), (3.0, [0, 1.0, 0]), (3.5, [0, 0, 0])])
        a.rot(brow, [(0, [0, 0, -14 * k]), (3.0, [0, 0, -14 * k]), (3.5, [0, 0, 0])])
    a.sound(1.7, 'thud').sound(2.9, 'grunt')
    return fought(a, both=True, clear='rl', weapon=None)


def b_aletazo():
    """3.4 s (BossState.ALETAZO, 68 t; the wings: f_aletazo). Wound up small, his arms wrapped in; all the way round on one foot with the wing out (0.85 s); round again the other way (1.7 s); then he
    rears up, arms and chest thrown open (2.3 s), and shuts on you with everything (2.65 s)."""
    a = angry(B('aletazo', 3.4, 'hold'))
    hug = two([-62, -30, 6], 1.05)
    out = two([-20, 0, 84], 1.35)
    fa.poses(a, [
        (0, None, REST),
        (.34, 'easeOutQuad', dict(hip=[4, 46, 4], at=[0, -2.4, .8], torso=[12, 34, 4], body=.88, **hug, r_at=[1, 0, -4], l_at=[-1, 0, -4], leg_r=[-16, 0, 12], leg_l=[18, 0, -10])),
        (.62, 'easeInOutSine', dict(hip=[5, 62, 5], at=[0, -3.0, 1.0], torso=[14, 42, 4], body=.85)),
        (.85, 'strike', dict(hip=[2, -150, -4], at=[0, .8, -1.2], torso=[2, -26, -6], body=1.10, **out, r_at=[0, 0, 0], l_at=[0, 0, 0], leg_r=[-26, 0, 6], leg_l=[34, 0, -6])),
        (1.02, 'easeOutQuad', dict(hip=[6, -318, -3], at=[0, -.6, -.6], torso=[8, -34, -4], body=.98, leg_r=[-10, 0, 10], leg_l=[14, 0, -10])),
        (1.30, 'easeInOutSine', dict(hip=[5, -418, -5], at=[0, -2.8, .8], torso=[14, -40, -4], body=.86, **hug, r_at=[1, 0, -4], l_at=[-1, 0, -4], leg_r=[18, 0, 10], leg_l=[-16, 0, -12])),
        (1.48, 'easeInOutSine', dict(hip=[5, -424, -5], at=[0, -3.1, 1.0], torso=[14, -44, -4], body=.84)),
        (1.70, 'strike', dict(hip=[2, -210, 4], at=[0, .8, -1.2], torso=[2, 26, 6], body=1.10, **out, r_at=[0, 0, 0], l_at=[0, 0, 0], leg_r=[34, 0, 6], leg_l=[-26, 0, -6])),
        (1.88, 'easeOutQuad', dict(hip=[6, -42, 3], at=[0, -.6, -.6], torso=[8, 30, 4], body=.98, leg_r=[14, 0, 10], leg_l=[-10, 0, -10])),
        (2.24, 'easeInOutSine', dict(hip=[-10, 0, 0], at=[0, 1.8, 2.2], torso=[-24, 0, 0], body=1.16, **two([-30, 0, 104], 1.6), leg_r=[16, 0, 10], leg_l=[4, 0, -8])),
        (2.50, 'easeInOutSine', dict(hip=[-13, 0, 0], at=[0, 2.3, 3.0], torso=[-30, 0, 0], body=1.19)),
        (2.65, 'strike', dict(hip=[13, 0, 0], at=[0, -1.4, -3.4], torso=[28, 0, 0], body=.84, **two([-88, -22, 0], 1.7), r_at=[0, 0, -3], l_at=[0, 0, -3], leg_r=[-30, 0, 8], leg_l=[24, 0, -8])),
        (2.90, 'easeOutQuad', dict(at=[0, -1.0, -2.6], torso=[24, 0, 0], body=.95)),
        (3.40, 'easeInOutSine', dict(REST)),
    ], wrist=None)
    a.sound(.3, 'tell_heavy').sound(.8, 'swing').sound(1.2, 'tell').sound(1.65, 'swing').sound(2.3, 'tell_heavy').sound(2.62, 'swing')
    return fought(a, .85, 1.7, 2.65, both=True, clear='rl', weapon=None)


def b_rodillazo():
    """3.7 s (BossState.RODILLAZO, 74 t). Down on his haunches (0.4 s) and off: the right knee up to his chin, flying (0.75 to 1.15 s); lands, and round with the back of his left hand (2.0 s); then the
    right heel up over his head, leaning right back from it (2.6 s), and down like an axe (3.0 s)."""
    a = angry(B('rodillazo', 3.7, 'hold'))
    fa.poses(a, [
        (0, None, REST),
        (.30, 'easeOutQuad', dict(hip=[8, 0, 0], at=[0, -3.8, 1.8], torso=[20, 0, 0], body=.80, **two([34, 0, 30], 1.15), leg_r=[24, 0, 8], leg_l=[-22, 0, -8])),
        (.62, 'easeInOutSine', dict(hip=[10, 0, 0], at=[0, -4.4, 2.4], torso=[24, 0, 0], body=.77)),
        (.78, 'strike', dict(hip=[-14, 0, 3], at=[0, 1.4, -1.6], torso=[-10, 8, 0], body=1.14, r=[36, 0, 38], rr=1.2, l=[-84, 10, -30], lr=1.3, leg_r=[-104, 0, 2], leg_l=[46, 0, -5])),
        (1.08, 'easeInOutSine', dict(hip=[-10, 0, 3], at=[0, 1.2, -2.0], torso=[-4, 10, 0], body=1.08)),
        (1.18, 'easeInQuad', dict(hip=[8, 6, 0], at=[0, -2.6, -.6], torso=[16, 14, 0], body=.84, r=[-20, 0, 40], rr=1.0, l=[-70, -34, 6], lr=1.1, l_at=[-1, 0, -5], leg_r=[-26, 0, 10], leg_l=[22, 0, -8])),
        (1.66, 'easeInOutSine', dict(hip=[4, -38, 4], at=[-.8, -2.0, 1.0], torso=[10, -44, 6], body=.90, l=[-84, -58, 4], leg_r=[14, 0, 10], leg_l=[-14, 0, -10])),
        (1.86, 'easeInOutSine', dict(hip=[4, -43, 5], torso=[10, -48, 7])),
        (2.00, 'strike', dict(hip=[2, 34, -4], at=[.6, .4, -2.4], torso=[2, 40, -6], body=1.08, l=[-88, 10, -88], lr=1.9, l_at=[0, 0, 0], r=[10, 0, 44], leg_r=[-24, 0, 8], leg_l=[26, 0, -8])),
        (2.15, 'easeOutQuad', dict(hip=[3, 44, -5], torso=[4, 48, -7], l=[-86, 24, -106], lr=1.4)),
        (2.58, 'easeInOutSine', dict(hip=[-26, 0, 0], at=[0, .6, 2.8], torso=[-12, 0, 0], body=1.10, **two([20, 0, 62], 1.3), leg_r=[-138, 0, 2], leg_l=[26, 0, -6])),
        (2.86, 'easeInOutSine', dict(hip=[-31, 0, 0], at=[0, 1.1, 3.4], torso=[-14, 0, 0], leg_r=[-146, 0, 2])),
        (3.00, 'strike', dict(hip=[16, 0, 0], at=[0, -2.4, -3.0], torso=[24, 0, 0], body=.78, **two([-20, 0, 70], 1.3), leg_r=[-46, 0, 4], leg_l=[30, 0, -10])),
        (3.22, 'easeOutQuad', dict(at=[0, -1.6, -2.2], torso=[18, 0, 0], body=.94)),
        (3.70, 'easeInOutSine', dict(REST)),
    ], wrist=None)
    a.sound(.2, 'tell_heavy').sound(.76, 'grunt').sound(1.5, 'tell').sound(1.96, 'swing').sound(2.6, 'tell_heavy').sound(2.96, 'swing')
    return fought(a, .78, 2.0, 3.0, both=True, clear='rl', weapon=None)


def b_puno_pure():
    """3.8 s (BossState.PUNO_PURE, 76 t; the fist: client/Held). It swells on the end of his right arm and drags it down, a gulp at a time (to 0.9 s); the shoulder goes and he pulls it (1.0 s), grins,
    winds right round behind it (1.7 s), and throws it, all of him after it (1.9 s); it carries him forward; up over his head with both (2.8 s), and down into the sand (3.1 s)."""
    a = angry(B('puno_pure', 3.8, 'hold'))
    heavy = dict(hip=[2, 18, 8], at=[1.4, -2.2, 1.0], torso=[8, 22, 14], r=[8, 0, 34], rr=1.2, l=[-60, 10, -40], lr=1.1, leg_r=[-10, 0, 14], leg_l=[12, 0, -10], body=.93)
    rows = [(0, None, REST)]
    for i in range(4):
        rows.append((round(.2 + .2 * i, 2), 'easeInOutSine', dict(heavy, at=[1.0 + .3 * i, -1.4 - .4 * i, .8], torso=[8, 20, 9 + 3 * i + (3 if i % 2 else 0)], body=.96 - .03 * (i % 2), rr=1.05 + .08 * i)))
    rows += [
        (.92, 'easeInOutSine', dict(heavy, hip=[-3, 34, 8], torso=[-4, 40, 12], r=[22, 0, 46])),
        (1.02, 'strike', dict(hip=[4, 2, 2], at=[.4, -1.4, -1.4], torso=[10, 6, 4], r=[-34, 0, 40], rr=1.2, l=[10, 0, -40])),
        (1.18, 'easeOutBack', dict(hip=[-6, 24, 6], at=[1.0, -.8, 1.4], torso=[-10, 28, 8], r=[14, 0, 44], l=[-88, 6, -8], lr=1.35, body=1.02)),
        (1.50, 'easeInOutSine', dict(hip=[-6, 44, 9], at=[1.6, -2.4, 2.8], torso=[-8, 52, 10], r=[44, 0, 52], rr=1.3, l=[-86, 22, -4], leg_r=[22, 0, 12], leg_l=[-26, 0, -8], body=.92)),
        (1.76, 'easeInOutSine', dict(hip=[-7, 50, 10], at=[1.8, -2.8, 3.2], torso=[-9, 58, 11], r=[50, 0, 54])),
        (1.90, 'strike', dict(hip=[10, -26, -4], at=[-.8, -.8, -4.4], torso=[18, -38, -4], r=[-88, 4, 4], rr=2.5, r_at=[0, 0, -2], l=[36, 0, -46], lr=1.0, leg_r=[-38, 0, 6], leg_l=[34, 0, -8], body=1.08)),
        (2.10, 'easeOutQuad', dict(hip=[12, -34, -6], at=[-1, -1.6, -4.0], torso=[22, -44, -5], rr=2.2, body=.98)),
        (2.44, 'easeInOutSine', dict(hip=[6, -8, 0], at=[0, -2.0, -.6], torso=[18, -10, 2], r=[-50, 0, 24], rr=1.3, r_at=[0, 0, 0], l=[-50, 0, -30], leg_r=[-12, 0, 10], leg_l=[14, 0, -10], body=.92)),
        (2.78, 'easeInOutSine', dict(hip=[-12, 0, 0], at=[0, 2.0, 1.6], torso=[-26, 0, 0], body=1.16, **two([-184, 0, 12], 1.5), leg_r=[14, 0, 7], leg_l=[14, 0, -7])),
        (2.96, 'easeInOutSine', dict(hip=[-14, 0, 0], at=[0, 2.6, 2.0], torso=[-30, 0, 0], body=1.18)),
        (3.10, 'strike', dict(hip=[18, 0, 0], at=[0, -3.0, -2.6], torso=[36, 0, 0], body=.74, **two([-62, 0, 8], 1.7), leg_r=[-30, 0, 16], leg_l=[-30, 0, -16])),
        (3.34, 'easeOutQuad', dict(at=[0, -2.2, -2.0], torso=[30, 0, 0], body=.90)),
        (3.80, 'easeInOutSine', dict(REST))]
    fa.poses(a, rows, wrist=None)
    a.sound(.1, 'tell').sound(1.2, 'chuckle').sound(1.45, 'tell_heavy').sound(1.86, 'swing').sound(2.7, 'tell_heavy')
    return fought(a, 1.02, 1.9, 3.1, both=True, clear='rl', weapon=None)


def b_vanazo():
    """6.4 s (BossState.VANAZO, 128 t; the van itself: boss/Bronca.hold, on the same ticks). It comes to his hands (1.0 s) and he staggers under it, out to his right; round with it (2.0 to 2.45 s),
    dragged after; up over his head on his toes (3.3 s) and down (3.7 s); again (5.1 s); lets go of it, dusts his hands off."""
    a = angry(B('vanazo', 6.4, 'hold'))
    right = dict(hip=[2, 34, 10], at=[1.6, -2.6, 1.6], torso=[8, 40, 10], r=[-78, 26, 96], rr=1.5, l=[-80, -40, 10], lr=1.6, l_at=[-1, 0, -5], r_at=[0, 0, 0], leg_r=[-12, 0, 16], leg_l=[14, 0, -14], body=.92)
    left = dict(hip=[4, -40, -10], at=[-1.6, -1.8, -1.0], torso=[10, -46, -10], l=[-78, -26, -96], lr=1.5, r=[-80, 40, -10], rr=1.6, r_at=[1, 0, -5], l_at=[0, 0, 0], leg_r=[16, 0, 14], leg_l=[-14, 0, -16], body=.96)
    up = dict(hip=[-10, 0, 0], at=[0, 1.4, 2.4], torso=[-22, 0, 0], **two([-186, 0, 8], 1.7), **HOME, leg_r=[16, 0, 10], leg_l=[2, 0, -10], body=1.12)
    down = dict(hip=[16, 0, 0], at=[0, -2.8, -2.4], torso=[34, 0, 0], **two([-86, 0, 4], 1.9), **HOME, leg_r=[-34, 0, 12], leg_l=[16, 0, -12], body=.76)
    rows = [(0, None, REST), (.30, 'easeOutBack', dict(REST, **two([-96, 0, 24], 1.7), torso=[-8, 0, 0], hip=[-4, 0, 0])), (.80, 'easeInOutSine', dict(REST, **two([-90, 4, 16], 1.5), torso=[4, 14, 4], at=[0, -1.6, .8]))]
    rows += [(1.05, 'easeInOutSine', dict(right, body=.86, at=[1.8, -3.6, 1.6])), (1.30, 'easeInOutSine', right), (1.60, 'easeInOutSine', dict(right, hip=[1, 40, 12], torso=[6, 46, 12])), (1.94, 'easeInOutSine', dict(right, hip=[0, 50, 12], torso=[4, 54, 12], body=.88)),
             (2.20, 'easeInQuad', dict(hip=[2, 0, 0], at=[0, -1.0, -2.0], torso=[10, 0, 0], **two([-88, 0, 4], 1.8), r_at=[0, 0, -3], l_at=[0, 0, -3], leg_r=[-20, 0, 12], leg_l=[16, 0, -12], body=1.04)), (2.45, 'easeOutQuad', left), (2.72, 'easeOutQuad', dict(left, hip=[5, -50, -13], torso=[12, -54, -12], body=.90))]
    for d in (3.7, 5.1):
        rows += [(round(d - .65, 2), 'easeInOutSine', up), (round(d - .25, 2), 'easeInOutSine', dict(up, hip=[-13, 0, 0], at=[0, 2.0, 3.0], torso=[-28, 0, 0], body=1.15)), (d, 'strike', down), (round(d + .3, 2), 'easeOutQuad', dict(down, body=.88, at=[0, -2.4, -2.0]))]
    rows += [(5.7, 'easeInOutSine', dict(down, body=.94, torso=[26, 0, 0], at=[0, -2.2, -1.4])), (5.92, 'easeOutBack', dict(REST, torso=[-8, 0, 0], **two([-74, -26, 0], 1.2), r_at=[1, 0, -4], l_at=[-1, 0, -4], body=1.04)),
             (6.04, 'easeInOutSine', dict(r=[-92, -26, 0], l=[-58, 26, 0])), (6.16, 'easeInOutSine', dict(r=[-58, -26, 0], l=[-92, 26, 0])), (6.4, 'easeInOutSine', dict(REST))]
    fa.poses(a, rows, wrist=None)
    a.sound(.3, 'grunt').sound(1.4, 'tell_heavy').sound(2.0, 'roar_small').sound(3.1, 'tell_heavy').sound(4.5, 'tell_heavy').sound(4.9, 'roar_small')
    return fought(a, 2.1, 3.7, 5.1, both=True, clear='rl', weapon=None)


def b_surf():
    """1.6 s, round and round (BossState.SURF). Side on along the roof, knees deep, arms out for balance, all of him giving with the road; one hand's shaka out front."""
    a = angry(B('surf', 1.6, True))
    side = dict(hip=[0, 62, 0], at=[0, -3.0, 0], torso=[8, -26, 0], body=.90, r=[-30, 0, 88], rr=1.4, l=[-84, 0, -52], lr=1.5, leg_r=[-4, 0, 30], leg_l=[4, 0, -30], wrist=[0, 0, 0], **HOME)
    fa.poses(a, [(0, None, side), (.4, 'easeInOutSine', dict(side, hip=[5, 58, 7], at=[.6, -3.8, 0], torso=[12, -22, 8], body=.85, r=[-46, 0, 104], l=[-74, 0, -40])), (.8, 'easeInOutSine', dict(side, hip=[-3, 66, 0], at=[0, -2.6, 0], body=.94)),
                 (1.2, 'easeInOutSine', dict(side, hip=[-5, 60, -8], at=[-.6, -3.6, 0], torso=[4, -28, -9], body=.86, r=[-14, 0, 70], l=[-96, 0, -66])), (1.6, 'easeInOutSine', side)], wrist=None)
    return fought(a, both=True, clear='rl', weapon=None)


REWORK = [b_aletazo, b_rodillazo, b_puno_pure, b_vanazo, b_surf, b_corrida, b_molcajete, b_lluvia_sal, b_banderillas, b_remolino, b_rallador, b_mareado, b_trompo, b_orden, b_orden_izq, b_orden_der, b_orden_todo, b_orden_va, b_orden_corte_izq, b_orden_corte_der, b_orden_corte_todo, b_orden_fin, b_salsas, b_salsa_roja, b_salsa_verde, b_salsa_boil, b_salsas_fin,
          b_guard, b_riposte_wind, b_riposte, b_evade, b_cleaver_toss, b_echo_throw, b_burrito_toss, b_drunk_swig, b_drunk_flurry, b_haymaker, b_comal_slam,
          b_brick, b_qte_hold_cleaver, b_qte_hold_bottle, b_qte_hold_suplex, b_qte_fail_cleaver, b_qte_fail_bottle,
          b_qte_fail_suplex, b_qte_broken, b_p2_fry_volley, b_p2_mash_slam, b_p2_tot_throw, b_p2_stomp, b_p2_gravity]


# ===================================================================== phase two

KNEEL_ROOT = [0, -5, 0]
KNEEL_LEG_R = [-80, 0, 0]
KNEEL_LEG_L = [40, 0, 0]


def kneel(a, t0, t1):
    a.pos('root', [(t0, KNEEL_ROOT), (t1, KNEEL_ROOT)], 'lin')
    a.rot('leg_r', [(t0, KNEEL_LEG_R), (t1, KNEEL_LEG_R)], 'lin')
    a.rot('leg_l', [(t0, KNEEL_LEG_L), (t1, KNEEL_LEG_L)], 'lin')


def salt(key, since='kneel'):
    """A beat of the knockdown (boss/SaltScene, one clock over four states) in seconds from the start of the state it is in."""
    at = VOICE_BEATS.get('salt.' + key, 0)
    return round((at - {'kneel': 0, 'talk': VOICE_BEATS.get('salt.kneel_end', 92), 'season': VOICE_BEATS.get('salt.talk_end', 284), 'scream': VOICE_BEATS.get('salt.season_end', 486)}[since]) / 20.0, 2)


def clean(*ahead):
    """A clip whose arms are then kept out of his sides, his head and the ground (fight_body.clear). {@code ahead}: hands that are meant to be at his face or folded on
    him, (side, scene, beat, seconds before, seconds after, px): that shoulder comes forward."""
    def wrap(f):
        def made():
            import fight_body as FB
            a = f()
            name = f.__name__[2:]
            state = {'p2_kneel': 'kneel', 'p2_talk': 'talk', 'p2_season': 'season', 'p2_scream': 'scream', 'p2_arrive_sky': 'arrive'}.get(name, name[3:])
            windows = []
            windows += [(q, *w[1:]) for w in ahead if len(w) == 4 for q in w[0]]                    # (by the clip's own seconds: side, from, to, px)
            for side, of, b0, d0, b1, d1, px in [w for w in ahead if len(w) == 7]:
                at = salt if of == 'salt' else call
                w = (at(b0, state) if of == 'salt' or state != 'arrive' else at(b0)) + d0, (at(b1, state) if of == 'salt' or state != 'arrive' else at(b1)) + d1, px
                windows += [(q, *w) for q in side]
            return FB.clear(a, name, a.length, windows)
        made.__name__, made.__doc__ = f.__name__, f.__doc__
        return made
    return wrap


COUGHS = (1.4, 2.0, 2.75)
KNEEL_VIEW, KNEEL_OVER = [-116, 20, 0], [-116, 20, 66]          # his left fist, up in front of his eyes (nobody sees the length of that arm: they are his eyes); and turned over
BRACE_L, BRACE_R = [-24, 0, -34], [24, 0, 18]


@clean()
def b_p2_kneel():
    """The blow (0): his head goes back with it, his arms after it, and he hangs there a moment; down on one knee, a fist in the ground (salt.knee). It comes out of his
    mouth three times while he looks at it (his own eyes from salt.pov). Then his left hand, up in front of them (salt.hand), and he turns it over, slowly: he has
    not seen that colour on himself before. It shuts."""
    end, k, h = salt('kneel_end'), salt('knee'), salt('hand')
    a = B('p2_kneel', end, 'hold')
    a.scale('blood', [(0, SHOWN)], 'lin')
    a.scale('hand_blood', [(0, SHOWN)], 'lin')
    a.pos('root', [(0, [0, 0, 0]), (0.12, [0, 1.6, 3.4], 'easeOutExpo'), (0.5, [0, 1.0, 4.2], 'easeOutQuad'), (k, KNEEL_ROOT, 'easeInQuad'), (end, KNEEL_ROOT)], 'lin')
    a.rot('root', [(0, [0, 0, 0]), (0.12, [-10, 8, 9], 'easeOutExpo'), (0.5, [-12, 10, 11], 'easeOutQuad'), (k, [0, 0, 0], 'easeInQuad'), (end, [0, 0, 0])], 'lin')
    a.rot('leg_r', [(0, [0, 0, 0]), (0.14, [-34, 0, 4]), (0.5, [-26, 0, 4]), (k, KNEEL_LEG_R, 'easeInQuad'), (end, KNEEL_LEG_R)], 'lin')
    a.rot('leg_l', [(0, [0, 0, 0]), (0.14, [14, 0, -4]), (0.5, [20, 0, -4]), (k, KNEEL_LEG_L, 'easeInQuad'), (end, KNEEL_LEG_L)], 'lin')
    torso = [(0, [0, 0, 0]), (0.12, [-24, 10, 8], 'easeOutExpo'), (0.5, [-28, 12, 10], 'easeOutQuad'), (k, [40, 0, 0], 'easeInQuad'), (round(k + 0.2, 2), [30, 0, 0], 'easeOutQuad')]
    for c in COUGHS:
        torso += [(round(c - 0.12, 2), [27, 0, 0]), (c, [42, 0, 0], 'easeInExpo'), (round(c + 0.3, 2), [32, 0, 0], 'easeOutQuad')]
    torso += [(h, [32, 0, 0]), (round(h + 0.6, 2), [24, 0, 0], 'easeInOutSine'), (end, [22, 0, 0], 'easeInOutSine')]
    a.rot('torso', torso, 'lin')
    a.rot('arm_l', [(0, [-20, 0, -24]), (0.14, [-64, 0, -96], 'easeOutExpo'), (0.5, [-50, 0, -104], 'easeOutQuad'), (k, BRACE_L, 'easeInQuad'), (h, BRACE_L), (round(h + 0.6, 2), KNEEL_VIEW, 'easeInOutSine'),
                    (round(h + 0.75, 2), KNEEL_VIEW), (round(h + 1.25, 2), KNEEL_OVER, 'easeInOutSine'), (round(end - 0.35, 2), KNEEL_OVER), (round(end - 0.12, 2), [-76, 32, 58], 'easeInQuad'), (end, [-76, 32, 58])], 'lin')
    stretch(a, 'arm_l', [(0, 1), (0.14, 1.3), (k, 1), (h, 1), (round(h + 0.6, 2), 2.4, 'easeInOutSine'), (round(end - 0.35, 2), 2.4), (round(end - 0.12, 2), 1.25, 'easeInQuad'), (end, 1.25)])
    a.rot('arm_r', [(0, [-20, 0, 24]), (0.14, [-40, 0, 88], 'easeOutExpo'), (0.5, [-26, 0, 96], 'easeOutQuad'), (k, BRACE_R, 'easeInQuad'), (end, BRACE_R)], 'lin')
    stretch(a, 'arm_r', [(0, 1), (0.14, 1.3), (k, 1.3), (end, 1.3)])
    drop = [(0, [0, 0, 0])]
    for c in COUGHS:
        drop += [(round(c - EPS, 2), [0, 0, 0]), (c, [0, 0, 0]), (round(c + 0.35, 2), [0, -34, -2], 'easeInQuad'), (round(c + 0.35 + EPS, 2), [0, 0, 0])]
    a.pos('blood_drop', drop, 'lin')
    a.scale('body', [(0, [1, 1, 1]), (0.1, [1.12, 0.9, 1.12], 'easeOutExpo'), (0.5, [1, 1.03, 1]), (k, [1.12, 0.88, 1.12], 'easeInQuad'), (round(k + 0.25, 2), [1, 1, 1], 'easeOutQuad')]
            + [q for c in COUGHS for q in ((round(c - 0.1, 2), [1, 1, 1]), (c, [1.07, 0.93, 1.07], 'easeInExpo'), (round(c + 0.25, 2), [1, 1, 1]))], 'lin')
    return a


@clean(('l', 'salt', 'wipe', 0.1, 'wipe', 0.7, 6.5))
def b_p2_talk():
    """His face comes up off his hand, and he likes what he has seen ("Heh heh... You made me BLEED, amigo": his shoulders, and the hand turned to show us); the back of
    it across his mouth (salt.wipe); up, and over us ("Okay, OKAY"); "Enough playing around": nothing moves but his head, down a little; the apron, off, at our feet
    (salt.rip); one side of his neck, and the other."""
    S = lambda q, d=0.0: round(salt(q, 'talk') + d, 2)
    end, bl, wipe, up, rip, crack, crack2 = S('talk_end'), S('bleed'), S('wipe'), S('up'), S('rip'), S('crack1'), S('crack2')
    stood = round(up + 0.75, 2)
    a = B('p2_talk', end, 'hold')
    a.scale('blood', [(0, SHOWN)], 'lin')
    a.scale('hand_blood', [(0, SHOWN)], 'lin')
    a.pos('root', [(0, KNEEL_ROOT), (round(up - 0.1, 2), KNEEL_ROOT), (round(up + 0.08, 2), [0, -5.6, 0]), (stood, [0, 0.5, 0], 'easeInOutSine'), (round(stood + 0.2, 2), [0, 0, 0]), (end, [0, 0, 0])], 'lin')
    a.rot('leg_r', [(0, KNEEL_LEG_R), (up, KNEEL_LEG_R), (stood, [0, 0, 4], 'easeInOutSine'), (end, [0, 0, 4])], 'lin')
    a.rot('leg_l', [(0, KNEEL_LEG_L), (up, KNEEL_LEG_L), (stood, [0, 0, -4], 'easeInOutSine'), (end, [0, 0, -4])], 'lin')
    show = [-58, 0, -78]                     # out at his side, the blood on it to us
    a.rot('arm_l', [(0, [-76, 32, 58]), (0.55, [-34, 0, -40], 'easeInOutSine'), (S('bled', 0.1), [-34, 0, -40]), (S('bled', 0.6), show, 'easeInOutSine'), (S('bled', 1.1), [-54, 0, -80]), (round(wipe - 0.15, 2), show),
                    (round(wipe + 0.2, 2), [-84, 62, 0], 'easeInOutSine'), (round(wipe + 0.62, 2), [-84, -6, 0], 'easeInOutSine'), (round(wipe + 0.95, 2), BRACE_L, 'easeInOutSine'),
                    (up, BRACE_L), (stood, [-12, 0, -26], 'easeInOutSine'), (round(rip - 0.35, 2), [-10, 0, -24]), (rip, [-6, 0, -30]), (round(rip + 0.3, 2), [6, 0, -40], 'easeOutQuad'),
                    (round(rip + 0.9, 2), [-8, 0, -24], 'easeInOutSine'), (end, [-8, 0, -24])], 'lin')
    stretch(a, 'arm_l', [(0, 1.25), (0.55, 1), (S('bled', 0.1), 1), (S('bled', 0.6), 1.2), (round(wipe - 0.15, 2), 1.2), (round(wipe + 0.2, 2), 1.45), (round(wipe + 0.62, 2), 1.45), (round(wipe + 0.95, 2), 1)])
    # a push off the ground; two fists at his sides; and it is off him
    a.rot('arm_r', [(0, BRACE_R), (up, BRACE_R), (round(up + 0.35, 2), [30, 0, 26], 'easeOutQuad'), (stood, [-12, 0, 26], 'easeInOutSine'), (round(rip - 0.35, 2), [-10, 0, 24]),
                    (round(rip - 0.05, 2), [-34, -30, 8], 'easeInOutSine'), (round(rip + 0.02, 2), [-34, -30, 8]), (round(rip + 0.24, 2), [-104, 6, 40], 'easeOutExpo'), (round(rip + 0.55, 2), [-84, 6, 48]),
                    (round(rip + 1.0, 2), [-8, 0, 24], 'easeInOutSine'), (end, [-8, 0, 24])], 'lin')
    stretch(a, 'arm_r', [(0, 1.3), (up, 1.3), (stood, 1), (round(rip - 0.35, 2), 1), (round(rip - 0.05, 2), 1.3), (round(rip + 0.24, 2), 1.45), (round(rip + 1.0, 2), 1)])
    # end over end at the lens (client/Cinematic, panel 309: 1.6 1.1 5.4), and past it
    a.pos('apron', [(0, [0, 0, 0]), (rip, [0, 0, 0]), (round(rip + 0.12, 2), [-4, 3, -10], 'easeOutQuad'), (round(rip + 0.5, 2), [-16.4, 4.6, -46], 'easeInQuad'), (round(rip + 0.62, 2), [-21, 6, -66])], 'lin')
    a.rot('apron', [(0, [0, 0, 0]), (rip, [0, 0, 0]), (round(rip + 0.5, 2), [-28, 24, 220], 'easeOutQuad'), (round(rip + 0.62, 2), [-34, 30, 260])], 'lin')
    a.scale('apron', [(0, SHOWN), (round(rip + 0.62, 2), SHOWN), (round(rip + 0.64, 2), HIDDEN), (end, HIDDEN)], 'lin')
    torso = [(0, [22, 0, 0]), (0.55, [5, 0, 0], 'easeInOutSine'), (bl, [4, 0, 0])]
    torso += [(round(bl + 0.15 + 0.11 * i, 2), [9 if i % 2 else 3, 0, 0]) for i in range(7)]
    torso += [(S('bled', 0.15), [2, 0, 0]), (S('bled', 0.6), [-3, -7, 3], 'easeInOutSine'), (round(wipe - 0.1, 2), [-2, -8, 3]), (round(wipe + 0.6, 2), [2, 6, -3], 'easeInOutSine'), (round(wipe + 0.95, 2), [6, 0, 0], 'easeInOutSine'),
              (up, [16, 0, 0], 'easeInOutSine'), (stood, [-5, 0, 0], 'easeInOutSine'), (S('cold'), [-3, 0, 0]), (S('cold', 0.6), [7, 0, 0], 'easeInOutSine'), (round(rip - 0.4, 2), [7, 0, 0]),
              (round(rip - 0.02, 2), [10, -12, 0], 'easeInOutSine'), (round(rip + 0.24, 2), [-4, 16, -4], 'easeOutExpo'), (round(rip + 0.95, 2), [0, 0, 0], 'easeInOutSine'), (round(crack - 0.12, 2), [2, 0, 0]),
              (crack, [2, 0, -15], 'easeOutExpo'), (round(crack2 - 0.12, 2), [2, 0, -13]), (crack2, [2, 0, 15], 'easeOutExpo'), (round(crack2 + 0.28, 2), [2, 0, 13]), (end, [0, 0, 0], 'easeInOutSine')]
    a.rot('torso', torso, 'lin')
    a.scale('body', [(0, [1, 1, 1]), (up, [1, 1, 1]), (round(up + 0.1, 2), [1.06, 0.94, 1.06]), (stood, [0.97, 1.05, 0.97]), (round(stood + 0.3, 2), [1, 1, 1]), (round(rip + 0.02, 2), [1, 1, 1]), (round(rip + 0.2, 2), [1.05, 0.98, 1.05]),
                     (round(rip + 0.6, 2), [1, 1, 1])], 'lin')
    return a


@clean(('r', 'salt', 'kiss', -0.4, 'kiss', 0.0, 6.5))
def b_p2_season():
    """He looks up, a palm to it: "A little bit of salt..."; his fingers (salt.snap), and something the size of him comes down out of the sky and pulls up over his head
    (salt.stop); it shakes itself out over him (salt.pour) and he opens his arms and shuts his eyes; it bursts (salt.burst), he takes hold of all of it, and it goes
    into him (salt.bake: the entity bakes him); "Mmm, and nice and GOLDEN!", his fingers to his lips (salt.kiss); and then nothing in his face at all (salt.gone)."""
    S = lambda q, d=0.0: round(salt(q, 'season') + d, 2)
    end, snap, stop, pour, burst, bake, kiss, gone = (S(q) for q in ('season_end', 'snap', 'stop', 'pour', 'burst', 'bake', 'kiss', 'gone'))
    a = B('p2_season', end, 'hold')
    a.scale('blood', [(0, SHOWN)], 'lin')
    a.scale('giant_shaker', [(0, HIDDEN), (round(snap + 0.03, 2), HIDDEN), (round(snap + 0.05, 2), SHOWN), (stop, [0.9, 1.16, 0.9]), (round(stop + 0.08, 2), [1.12, 0.86, 1.12], 'easeOutQuad'), (round(stop + 0.25, 2), SHOWN), (round(burst - 0.12, 2), SHOWN),
                             (burst, [1.35, 1.2, 1.35], 'easeInQuad'), (round(burst + 0.05, 2), HIDDEN), (end, HIDDEN)], 'lin')
    n = int((burst - pour - 0.1) / 0.13)
    a.pos('giant_shaker', [(0, [0, 250, 0]), (round(snap + 0.05, 2), [0, 250, 0]), (stop, [0, -3, 0], 'easeInQuad'), (round(stop + 0.12, 2), [0, 3, 0], 'easeOutQuad'), (round(stop + 0.25, 2), [0, 0, 0])]
          + [(round(pour + 0.13 * i, 2), [1.4 if i % 2 else -1.4, 1.6 if i % 2 else -0.6, 0]) for i in range(n)] + [(round(burst - 0.05, 2), [0, 0, 0])], 'lin')
    a.rot('giant_shaker', [(0, [0, 0, 0]), (round(snap + 0.05, 2), [0, -260, 0]), (stop, [0, 0, 0], 'easeOutQuad')]
          + [(round(pour + 0.13 * i, 2), [5 if i % 3 == 0 else -4, 0, 15 if i % 2 else -15]) for i in range(n)] + [(round(burst - 0.05, 2), [0, 0, 0])], 'lin')
    for arm, s in (('arm_r', 1), ('arm_l', -1)):
        up = [(0, [-8, 0, 24 * s]), (0.6, [-152, 0, 26 * s], 'easeInOutSine'), (round(snap - 0.35, 2), [-156, 0, 24 * s]), (round(snap - 0.12, 2), [-140, 0, 30 * s]), (snap, [-172, 0, 20 * s], 'easeOutExpo'), (round(stop + 0.05, 2), [-168, 0, 22 * s])] if s > 0 \
            else [(0, [-8, 0, 24 * s]), (0.6, [-6, 0, 28 * s]), (round(stop + 0.05, 2), [-6, 0, 28 * s])]
        a.rot(arm, up + [(round(pour + 0.35, 2), [-52, 0, 104 * s], 'easeInOutSine'), (round((pour + burst) / 2, 2), [-60, 0, 114 * s], 'easeInOutSine'), (round(burst - 0.1, 2), [-56, 0, 108 * s], 'easeInOutSine'),
                         (round(burst + 0.08, 2), [-150, 0, 40 * s], 'easeOutExpo'), (round(bake - 0.12, 2), [-146, 0, 34 * s]), (bake, [-24, 0, 40 * s], 'easeInExpo'), (round(bake + 0.35, 2), [-20, 0, 44 * s]), (round(bake + 0.9, 2), [-16, 0, 30 * s], 'easeInOutSine')]
              + ([(round(kiss - 0.75, 2), [-16, 0, 30]), (round(kiss - 0.28, 2), [-94, -34, 0], 'easeInOutSine'), (round(kiss - 0.05, 2), [-96, -36, 0]), (round(kiss + 0.18, 2), [-128, 8, 62], 'easeOutBack'), (round(gone + 0.1, 2), [-122, 8, 64]),
                  (round(gone + 0.6, 2), [-14, 0, 26], 'easeInOutSine')] if s > 0 else [(round(kiss - 0.5, 2), [-16, 0, -30]), (gone, [-14, 0, -32]), (round(gone + 0.6, 2), [-12, 0, -26], 'easeInOutSine')]), 'lin')
        stretch(a, arm, ([(0, 1), (0.6, 1.4), (stop, 1.4)] if s > 0 else [(0, 1), (stop, 1)]) + [(round(pour + 0.35, 2), 1.25), (round(burst - 0.1, 2), 1.25), (round(burst + 0.08, 2), 1.4), (bake, 1), (round(kiss - 0.75, 2), 1)]
                + ([(round(kiss - 0.28, 2), 1.5), (round(kiss + 0.18, 2), 1.35), (round(gone + 0.1, 2), 1.35), (round(gone + 0.6, 2), 1)] if s > 0 else []))
    a.pos('root', [(0, [0, 0, 0]), (pour, [0, 0, 0]), (round(burst - 0.1, 2), [0, 2.4, 0], 'easeInOutSine'), (round(burst + 0.1, 2), [0, 3.2, 0]), (round(bake - 0.1, 2), [0, 3.2, 0]), (bake, [0, -2.2, 0], 'easeInExpo'), (round(bake + 0.35, 2), [0, 0, 0], 'easeOutBack'), (end, [0, 0, 0])], 'lin')
    for leg, s in (('leg_r', 1), ('leg_l', -1)):
        a.rot(leg, [(0, [0, 0, 4 * s]), (pour, [0, 0, 4 * s]), (round(burst - 0.1, 2), [12, 0, 6 * s], 'easeInOutSine'), (bake, [0, 0, 12 * s], 'easeInExpo'), (round(bake + 0.5, 2), [0, 0, 5 * s]), (end, [0, 0, 5 * s])], 'lin')
    a.scale('body', [(0, [1, 1, 1]), (pour, [1, 1, 1])] + [(round(pour + 0.35 * i + 0.2, 2), [1 + 0.016 * (i + 1), 1 + 0.02 * (i + 1), 1 + 0.016 * (i + 1)]) for i in range(int((burst - pour) / 0.35))]
            + [(round(bake - 0.1, 2), [1.08, 1.1, 1.08]), (bake, [1.24, 0.84, 1.24], 'easeInExpo'), (round(bake + 0.25, 2), [0.96, 1.08, 0.96], 'easeOutQuad'), (round(bake + 0.5, 2), [1.03, 1.03, 1.03]), (end, [1.02, 1.02, 1.02])], 'lin')
    a.rot('torso', [(0, [0, 0, 0]), (0.6, [-17, 0, -4], 'easeInOutSine'), (round(snap - 0.1, 2), [-15, 0, -4]), (snap, [-20, 0, -5], 'easeOutQuad'), (stop, [-20, 0, -2]), (round(pour + 0.4, 2), [-27, 0, 0], 'easeInOutSine')]
          + [(round(pour + 0.4 + 0.55 * i, 2), [-27, 0, 5 if i % 2 else -5], 'easeInOutSine') for i in range(1, int((burst - pour - 0.4) / 0.55) + 1)]
          + [(round(burst + 0.08, 2), [-30, 0, 0], 'easeOutQuad'), (round(bake - 0.1, 2), [-26, 0, 0]), (bake, [24, 0, 0], 'easeInExpo'), (round(bake + 0.3, 2), [14, 0, 0]), (round(bake + 0.95, 2), [-6, 0, 0], 'easeInOutSine'), (round(kiss - 0.75, 2), [-4, 0, 3]),
             (round(kiss - 0.28, 2), [5, 0, 2], 'easeInOutSine'), (round(kiss + 0.18, 2), [-11, 0, 5], 'easeOutBack'), (gone, [-9, 0, 4]), (round(gone + 0.6, 2), [5, 0, 0], 'easeInOutSine'), (end, [6, 0, 0])], 'lin')
    return a


def chefs_kiss(kiss, s, end):
    """The right hand's chef's kiss on "GOLDEN": fingers to his lips (kiss - 0.35 s), flung open (kiss + 0.1);
    the left arm stays out."""
    if s < 0 or kiss + 0.1 > end:
        return [(end, [-30, 0, 40 * s])]
    return [(round(kiss - 0.6, 2), [-30, 0, 40]), (round(kiss - 0.3, 2), [-96, -40, 0], 'easeInOutSine'),
            (round(kiss + 0.1, 2), [-130, 20, 60], 'easeOutBack'), (round(min(end, kiss + 0.6), 2), [-120, 20, 60]),
            (end, [-40, 0, 40], 'easeInOutSine')] if kiss + 0.6 < end else [(round(kiss - 0.3, 2), [-96, -40, 0]), (end, [-130, 20, 60])]


def chefs_kiss_reach(kiss, s, end):
    if s < 0 or kiss + 0.1 > end:
        return []
    return [(round(kiss - 0.6, 2), 1), (round(kiss - 0.3, 2), 1.55), (round(kiss + 0.1, 2), 1.3), (end, 1)]


@clean()
def b_p2_scream():
    """He does not scream (2026-12-24, the user): a breath in, his eyes shut, his chin on his chest; and he lets it go (salt.scream): his arms open at his sides, his chin
    comes up, he is off the ground, and he is smiling, while the butter lands on his head, the fry wings tear out and the crown comes down (the form controller's
    p2_sprout). Everything round him is torn up; nothing in him shakes; held, all the way to the white."""
    c, end = salt('scream', 'scream'), salt('scream_end', 'scream')
    a = angry(B('p2_scream', end, 'hold'))
    a.scale('blood', [(0, SHOWN)], 'lin')
    a.pos('root', [(0, [0, 0, 0]), (round(c - .08, 2), [0, -.7, 0], 'easeInOutSine'), (round(c + .3, 2), [0, 4, 0], OUTQ), (round(c + 1.4, 2), [0, 6, 0], IO), (end, [0, 5.4, 0], IO)], 'lin')
    a.rot('torso', [(0, [2, 0, 0]), (round(c - .1, 2), [15, 0, 0], 'easeInOutSine'), (round(c + .28, 2), [-11, 0, 0], OUTQ), (end, [-8, 0, 0], IO)], 'lin')
    for arm, s in (('arm_r', 1), ('arm_l', -1)):
        a.rot(arm, [(0, [-8, 0, 20 * s]), (round(c - .1, 2), [-4, 0, 11 * s], 'easeInOutSine'), (round(c + .32, 2), [-20, 0, 64 * s], OUTQ), (end, [-22, 0, 71 * s], IO)], 'lin')
        stretch(a, arm, [(0, 1), (round(c - .1, 2), 1), (round(c + .32, 2), 1.3), (end, 1.3)])
    for leg, s in (('leg_r', 1), ('leg_l', -1)):
        a.rot(leg, [(0, [0, 0, 5 * s]), (c, [0, 0, 5 * s]), (round(c + .7, 2), [8, 0, 7 * s], IO), (end, [11, 0, 7 * s], IO)])
    a.scale('body', [(0, [1.02, 1.02, 1.02]), (round(c - .1, 2), [1.05, .97, 1.05], 'easeInOutSine'), (round(c + .12, 2), [.97, 1.07, .97], OUTQ), (round(c + .7, 2), [1.03, 1.04, 1.03], IO), (end, [1.03, 1.04, 1.03])], 'lin')
    a.sound(round(c + 0.25, 2), 'sprout').sound(round(c + 0.55, 2), 'sprout').sound(round(c + 0.95, 2), 'flap').sound(round(c + 1.45, 2), 'flap')
    return a


def b_p2_arrive():
    """2.5 s (BossState.P2_ARRIVE, 50 t). In his potato dimension: hanging in the air, arms folded,
    wings beating; he points at you (1.6 s) and laughs."""
    a = angry(B('p2_arrive', 2.5, 'hold'))
    a.pos('root', [(0, [0, 2, 0]), (0.6, [0, 0, 0]), (1.2, [0, 1.5, 0]), (1.8, [0, 0, 0]), (2.5, [0, 1, 0])])
    a.rot('arm_r', [(0, [-80, -55, 0]), (1.4, [-80, -55, 0]), (1.6, [-92, 0, 6], 'easeOutBack'), (2.5, [-92, 0, 6])], 'lin')
    stretch(a, 'arm_r', [(0, 1.1), (1.4, 1.1), (1.6, 1.7), (2.5, 1.7)])
    a.rot('arm_l', [(0, [-80, 55, 0]), (2.5, [-80, 55, 0])], 'lin')
    stretch(a, 'arm_l', [(0, 1.1)])
    for leg, s in (('leg_r', 1), ('leg_l', -1)):
        a.rot(leg, [(0, [14, 0, 4 * s]), (1.0, [22, 0, 6 * s]), (2.5, [14, 0, 4 * s])])
    a.rot('torso', [(0, [-6, 0, 0]), (1.6, [-6, 0, 0])]
          + [(round(1.7 + 0.1 * i, 2), [-12 if i % 2 else -4, 0, 0]) for i in range(8)], 'lin')
    a.sound(1.6, 'chuckle').sound(1.9, 'chuckle')
    return a


def b_fly():
    """1.0 s loop. Airborne: legs trailing, arms out for balance, bobbing on each wingbeat."""
    a = angry(B('fly', 1.0, True))
    a.pos('root', [(0, [0, 0, 0]), (0.25, [0, 1.6, 0]), (0.5, [0, 0, 0]), (0.75, [0, 1.6, 0]), (1.0, [0, 0, 0])])
    a.rot('torso', [(0, [12, 0, -3]), (0.5, [16, 0, 3]), (1.0, [12, 0, -3])])
    for arm, s in (('arm_r', 1), ('arm_l', -1)):
        a.rot(arm, [(0, [-30, 0, 40 * s]), (0.25, [-24, 0, 52 * s]), (0.5, [-30, 0, 40 * s]), (0.75, [-24, 0, 52 * s]),
                    (1.0, [-30, 0, 40 * s])])
    for leg, s in (('leg_r', 1), ('leg_l', -1)):
        a.rot(leg, [(0, [24 + 8 * s, 0, 4 * s]), (0.5, [24 - 8 * s, 0, 4 * s]), (1.0, [24 + 8 * s, 0, 4 * s])])
    return a


def b_p2_barrage():
    """2.7 s (BossState.P2_BARRAGE, 54 t). He sinks and winds both fists back behind him, shaking (0.6 s: the tell); then in, a fist every 0.15 s (0.7-1.9 s), all of him going round with each
    one; and up on his toes with both over his head, and down (2.3 s)."""
    a = angry(B('p2_barrage', 2.7, 'hold'))
    coil = dict(hip=[-6, 0, 0], at=[0, -3.2, 3.4], torso=[-10, 14, 0], body=.86, **two([52, 0, 34], 1.15), leg_r=[-10, 0, 10], leg_l=[34, 0, -9], **HOME)
    rows = [(0, None, dict(GUARD_POSE, wrist=[0, 0, 0], **{k: v for k, v in HOME.items() if k not in GUARD_POSE})), (.34, 'easeOutQuad', coil), (.46, 'easeInOutSine', dict(coil, hip=[-7, 0, 2])), (.58, 'easeInOutSine', dict(coil, hip=[-8, 0, -2]))]
    for i in range(9):
        t, s = round(.70 + .15 * i, 2), 1 if i % 2 == 0 else -1
        out, back = [-90, 8 * -s, 0], [30, 0, 34 * -s]
        rows.append((t, 'strike', dict(hip=[8, -9 * s, 3 * s], at=[-.6 * s, -.6 - .8 * (i % 2), -3.6], torso=[15, -24 * s, 0], body=1.06 if i % 2 else .96, r=out if s > 0 else [30, 0, 34], rr=2.0 if s > 0 else 1.0, l=out if s < 0 else [30, 0, -34],
                                       lr=2.0 if s < 0 else 1.0, leg_r=[-28 * s, 0, 7], leg_l=[28 * s, 0, -7])))
        a.sound(t, 'punch')
    rows += [(2.12, 'easeOutQuad', dict(hip=[-10, 0, 0], at=[0, 3.2, .6], torso=[-24, 0, 0], body=1.18, **two([-188, 0, 12], 1.5), leg_r=[14, 0, 6], leg_l=[14, 0, -6])),
             (2.20, 'easeInOutSine', dict(torso=[-27, 0, 0])),
             (2.30, 'strike', dict(hip=[14, 0, 0], at=[0, -2.8, -2.6], torso=[34, 0, 0], body=.76, **two([-58, 0, 10], 1.8), leg_r=[-24, 0, 14], leg_l=[-24, 0, -14])),
             (2.42, 'easeOutQuad', dict(at=[0, -2.0, -2.2], torso=[30, 0, 0], body=.9)),
             (2.70, 'easeInOutSine', dict(GUARD_POSE, wrist=[0, 0, 0], **{k: v for k, v in HOME.items() if k not in GUARD_POSE}))]
    fa.poses(a, rows, wrist=None)
    a.sound(.14, 'tell_heavy').sound(1.98, 'tell_heavy').sound(2.3, 'slam')
    return fought(a, 2.3, both=True, clear='', weapon=None)


def b_p2_meteor():
    """3.5 s (BossState.P2_METEOR, 70 t). Up there his arms go up and take hold of the sky (0.4 s), and he pulls it down with his whole body, one arm and the other, a potato to each pull (to 2.6 s);
    and a last one with both."""
    a = angry(B('p2_meteor', 3.5, 'hold'))
    rows = [(0, None, dict(GUARD_POSE, wrist=[0, 0, 0], **{k: v for k, v in HOME.items() if k not in GUARD_POSE})), (.40, 'easeOutBack', dict(hip=[-8, 0, 0], at=[0, 1.6, .6], torso=[-24, 0, 0], body=1.12, **two([-176, 0, 28], 1.55), leg_r=[20, 0, 8], leg_l=[10, 0, -8]))]
    for i in range(8):
        t, k = .62 + .26 * i, 1 if i % 2 == 0 else -1
        rows.append((round(t, 2), 'easeInOutSine', dict(hip=[-4, 9 * k, 7 * k], at=[0, .4, 0], torso=[-14, 12 * k, 8 * k], body=1.02, r=[-104, 0, 34] if k > 0 else [-186, 0, 24], rr=1.15 if k > 0 else 1.7,
                                                        l=[-104, 0, -34] if k < 0 else [-186, 0, -24], lr=1.15 if k < 0 else 1.7, leg_r=[20 if k > 0 else 4, 0, 8], leg_l=[4 if k > 0 else 20, 0, -8])))
    rows += [(2.78, 'easeInOutSine', dict(hip=[-10, 0, 0], at=[0, 1.6, 1.0], torso=[-28, 0, 0], body=1.14, **two([-190, 0, 16], 1.7))),
             (2.92, 'strike', dict(hip=[8, 0, 0], at=[0, -1.4, -1.6], torso=[22, 0, 0], body=.90, **two([-50, 0, 34], 1.5), leg_r=[-10, 0, 9], leg_l=[-4, 0, -9])), (3.5, 'easeInOutSine', dict(GUARD_POSE, wrist=[0, 0, 0], **{k: v for k, v in HOME.items() if k not in GUARD_POSE}))]
    fa.poses(a, rows, wrist=None)
    a.sound(.3, 'roar').sound(1.6, 'rumble')
    return fought(a, 2.92, both=True, clear='rl', weapon=None)


def b_van_throw():
    """2.6 s (BossState.VAN_THROW, 52 t). Under it, knees bent, back rounded (0.2 s); it comes up in two heaves, his legs shaking (1.1 s); over his head he finds his balance, a step under it one way and the
    other; all the way back (1.6 s), and it goes, and he nearly goes with it (1.8 s)."""
    a = angry(B('van_throw', 2.6, 'hold'))
    top = dict(hip=[-3, 0, 0], at=[0, .4, .4], torso=[-8, 0, 0], body=1.04, **two([-180, 0, 24], 1.6), leg_r=[-8, 0, 13], leg_l=[8, 0, -13])
    fa.poses(a, [
        (0, None, dict(REST, **two([-66, 0, 30], 1.2), torso=[12, 0, 0])),
        (.18, 'easeOutQuad', dict(hip=[12, 0, 0], at=[0, -4.4, -.6], torso=[26, 0, 0], body=.78, **two([-84, 0, 36], 1.35), leg_r=[-34, 0, 16], leg_l=[-34, 0, -16])),
        (.50, 'easeInOutSine', dict(hip=[4, 0, 4], at=[0, -2.0, .4], torso=[8, 0, 5], body=.92, **two([-126, 0, 34], 1.5), leg_r=[-18, 0, 15], leg_l=[-18, 0, -15])),
        (.66, 'easeInOutSine', dict(hip=[6, 0, -3], at=[0, -3.0, .4], torso=[12, 0, -4], body=.84)),
        (1.08, 'easeOutBack', top),
        (1.26, 'easeInOutSine', dict(top, hip=[-3, 0, 7], at=[1.4, 0, .4], torso=[-8, 0, 7], leg_r=[-30, 0, 13])),
        (1.42, 'easeInOutSine', dict(top, hip=[-5, 0, -6], at=[-1.2, .2, 1.0], torso=[-12, 0, -6], leg_l=[-26, 0, -13])),
        (1.64, 'easeInOutSine', dict(hip=[-15, 0, 0], at=[0, .8, 3.6], torso=[-32, 0, 0], body=1.14, **two([-206, 0, 16], 1.7), leg_r=[20, 0, 11], leg_l=[-10, 0, -11])),
        (1.80, 'strike', dict(hip=[18, 0, 0], at=[0, -1.8, -4.4], torso=[36, 0, 0], body=.88, **two([-62, 0, 12], 2.0), leg_r=[-40, 0, 9], leg_l=[40, 0, -9])),
        (2.00, 'easeOutQuad', dict(hip=[22, 0, 0], at=[0, -1.4, -3.6], torso=[30, 0, 0], **two([-30, 0, 50], 1.4), leg_l=[56, 0, -9])),
        (2.28, 'easeInOutSine', dict(hip=[-3, 0, 0], at=[0, -.6, 0], torso=[-4, 0, 0], body=1.02, **two([-20, 0, 58], 1.1), leg_r=[-6, 0, 9], leg_l=[8, 0, -9])),
        (2.60, 'easeInOutSine', dict(REST)),
    ], wrist=None)
    a.sound(0.3, 'grunt').sound(1.0, 'lift').sound(1.5, 'tell_heavy').sound(1.75, 'roar_small').sound(1.8, 'whoosh')
    return fought(a, 1.8, both=True, clear='rl', weapon=None)


def b_p2_dive():
    """0.5 s loop (BossState.P2_DIVE, AI-held). Head first out of the sky, corkscrewing, fists out."""
    a = angry(B('p2_dive', 0.5, True))
    a.rot('root', [(0, [70, 0, 0]), (0.5, [70, -360, 0])], 'lin')
    for arm, s in (('arm_r', 1), ('arm_l', -1)):
        a.rot(arm, [(0, [-170, 0, 16 * s])], 'lin')
        stretch(a, arm, [(0, 1.5)])
    for leg in ('leg_r', 'leg_l'):
        a.rot(leg, [(0, [20, 0, 0])], 'lin')
    a.sound(0, 'whoosh')
    return a


# ===================================================================== phase two: the limbs controller


# ===================================================================== phase two: El Coliseo Papa

POINT_R = [-95, -6, 4]          # pointing at the band stand, arm stretched


def call(key, since='arrive'):
    """A beat of the arrival (boss/WakeScene, one clock from P2_ARRIVE to P2_COUNT) in seconds from the start of the state it is in."""
    from_ = {'arrive': 0, 'notice': 'arrive_end', 'march': 'notice_end', 'wake': 'march_end', 'wait': 'wake_end', 'kick': 'wait_end'}[since]
    return round((VOICE_BEATS.get('call.' + key, 0) - (VOICE_BEATS.get('call.' + from_, 0) if from_ else 0)) / 20.0, 2)


CUP_R, CUP_L = [-116, -18, 14], [-116, 18, -14]                    # either side of his mouth
SHOULDER = [-176, -52, 14]                                        # the big spatula, back over it


@clean()
def b_p2_arrive_sky():
    """Down out of the sky, a fist first (the entity's fall); into the sand on it (call.land), and he stays there as long as he likes; up, and it is his face that comes up
    first. "WELCOME..." one arm, and the other; "...to MY COLISEUM!!!": all of it is his. "ARE YOU READY?!", at them, a fist for each side of the house when they are.
    Round, all at once (call.spin): "MUSIC, MAESTRO!!!" on his fingers (call.snap). And he holds it."""
    S = lambda q, d=0.0: round(call(q) + d, 2)
    end, land, rise, w, mine, r1, ready, r2, spin, snap = (S(q) for q in ('arrive_end', 'land', 'rise', 'welcome', 'mine', 'roar1', 'ready', 'roar2', 'spin', 'snap'))
    a = B('p2_arrive_sky', end, 'hold')
    up = round(rise + 0.55, 2)
    a.pos('root', [(0, [0, 2, 0]), (round(land - 0.1, 2), [0, 1, 0]), (land, [0, -6, 0], 'easeInQuad'), (rise, [0, -5.6, 0]), (up, [0, 0.8, 0], 'easeInOutSine'), (round(up + 0.2, 2), [0, 0, 0]), (round(ready + 0.4, 2), [0, 0, 0]), (round(r2 + 0.1, 2), [0, 2.2, 0], 'easeOutQuad'),
                   (round(r2 + 0.3, 2), [0, 0, 0], 'easeInQuad'), (end, [0, 0, 0])], 'lin')
    a.rot('root', [(0, [38, 0, 0]), (round(land - 0.35, 2), [30, 0, 0]), (land, [0, 0, 0], 'easeInQuad'), (end, [0, 0, 0])], 'lin')
    a.rot('leg_r', [(0, [34, 0, 8]), (round(land - 0.1, 2), [24, 0, 6]), (land, [-80, 0, 0], 'easeInQuad'), (rise, [-80, 0, 0]), (up, [0, 0, 6], 'easeInOutSine'), (end, [0, 0, 6])], 'lin')
    a.rot('leg_l', [(0, [20, 0, -8]), (round(land - 0.1, 2), [16, 0, -6]), (land, [40, 0, 0], 'easeInQuad'), (rise, [40, 0, 0]), (up, [0, 0, -6], 'easeInOutSine'), (end, [0, 0, -6])], 'lin')
    a.rot('torso', [(0, [10, 0, 0]), (round(land - 0.1, 2), [6, 0, 0]), (land, [46, 0, 0], 'easeInQuad'), (round(land + 0.25, 2), [40, 0, 0], 'easeOutQuad'), (rise, [38, 0, 0]), (round(rise + 0.3, 2), [12, 0, 0], 'easeInOutSine'), (up, [-4, 0, 0], 'easeInOutSine'),
                    (w, [-4, 0, 0]), (round(w + 0.35, 2), [-9, 5, 3], 'easeInOutSine'), (round(mine - 0.1, 2), [-8, -4, -3], 'easeInOutSine'), (round(mine + 0.35, 2), [-19, 0, 0], 'easeOutQuad'), (r1, [-17, 0, 2]), (round((r1 + ready) / 2, 2), [-15, 0, -3], 'easeInOutSine'), (ready, [-6, 0, 0], 'easeInOutSine'),
                    (round(ready + 0.42, 2), [-8, 0, 0]), (round(ready + 0.62, 2), [15, 0, 5], 'easeOutQuad'), (round(r2 - 0.05, 2), [13, 0, 4]), (round(r2 + 0.15, 2), [-18, 0, 0], 'easeOutBack'), (round(spin - 0.1, 2), [-12, 0, 0]), (round(spin + 0.35, 2), [4, 0, 0], 'easeInOutSine'), (round(snap - 0.2, 2), [-7, 0, -3]),
                    (snap, [7, 0, 2], 'easeOutQuad'), (round(snap + 0.6, 2), [3, 0, 1], 'easeInOutSine'), (S('hush', 0.8), [1, 0, 0], 'easeInOutSine'), (end, [3, 0, 1], 'easeInOutSine')], 'lin')
    pump = lambda t0, s: [(round(t0 + 0.42 * i, 2), v) for i, v in enumerate(([-146, 0, 46 * s], [-174, 0, 28 * s], [-146, 0, 46 * s], [-174, 0, 28 * s]))]
    a.rot('arm_r', [(0, [-172, 0, 6]), (round(land - 0.1, 2), [-160, 0, 6]), (land, [-30, 0, 22], 'easeInQuad'), (rise, [-30, 0, 22]), (up, [-10, 0, 26], 'easeInOutSine'), (w, [-10, 0, 26]), (round(w + 0.3, 2), [-66, -14, 86], 'easeOutBack'), (round(mine - 0.1, 2), [-64, -14, 84]),
                    (round(mine + 0.35, 2), [-150, 0, 62], 'easeOutBack'), (round(r1 + 0.4, 2), [-154, 0, 56]), (ready, [-20, 0, 28], 'easeInOutSine'), (round(ready + 0.4, 2), [-14, 0, 30]), (round(ready + 0.62, 2), [-92, -6, 34], 'easeOutBack'), (round(r2 - 0.1, 2), [-92, 4, 40])]
          + pump(r2 + 0.12, 1) + [(round(spin - 0.02, 2), [-60, 0, 40]), (round(spin + 0.3, 2), [-40, 0, 24], 'easeInOutSine'), (round(snap - 0.2, 2), [-150, 0, 20], 'easeInOutSine'), (snap, POINT_R, 'easeOutBack'), (end, POINT_R)], 'lin')
    a.rot('arm_l', [(0, [-14, 0, -30]), (round(land - 0.1, 2), [-14, 0, -40]), (land, [30, 0, -62], 'easeInQuad'), (rise, [24, 0, -54]), (up, [-10, 0, -26], 'easeInOutSine'), (round(w + 0.35, 2), [-10, 0, -28]), (round(w + 0.7, 2), [-66, 14, -86], 'easeOutBack'), (round(mine - 0.1, 2), [-64, 14, -84]),
                    (round(mine + 0.35, 2), [-150, 0, -62], 'easeOutBack'), (round(r1 + 0.4, 2), [-154, 0, -56]), (ready, [-20, 0, -28], 'easeInOutSine'), (round(ready + 0.4, 2), [-14, 0, -30]), (round(ready + 0.7, 2), [16, 0, -44], 'easeInOutSine'), (round(r2 - 0.1, 2), [16, 0, -44])]
          + pump(r2 + 0.33, -1)[:3] + [(round(spin + 0.3, 2), [-14, 0, -26], 'easeInOutSine'), (snap, [10, 0, -40], 'easeOutQuad'), (end, [8, 0, -38])], 'lin')
    stretch(a, 'arm_r', [(0, 1.4), (round(land - 0.1, 2), 1.3), (land, 1.6), (rise, 1.6), (up, 1), (w, 1), (round(w + 0.3, 2), 1.45), (round(r1 + 0.4, 2), 1.4), (ready, 1), (round(ready + 0.4, 2), 1), (round(ready + 0.62, 2), 1.5), (round(r2 + 0.12, 2), 1.3), (round(spin - 0.02, 2), 1.2), (round(spin + 0.3, 2), 1),
                         (round(snap - 0.2, 2), 1.1), (snap, 1.6, 'easeOutBack'), (end, 1.6)])
    stretch(a, 'arm_l', [(0, 1), (up, 1), (round(w + 0.35, 2), 1), (round(w + 0.7, 2), 1.45), (round(r1 + 0.4, 2), 1.4), (ready, 1), (round(r2 - 0.1, 2), 1), (round(r2 + 0.33, 2), 1.3), (round(spin - 0.02, 2), 1.2), (round(spin + 0.3, 2), 1)])
    a.scale('body', [(0, [0.94, 1.08, 0.94]), (land, [1.3, 0.74, 1.3], 'easeInQuad'), (round(land + 0.2, 2), [1.06, 0.95, 1.06], 'easeOutBack'), (rise, [1.05, 0.96, 1.05]), (up, [0.95, 1.07, 0.95], 'easeInOutSine'), (round(up + 0.25, 2), [1.02, 1.02, 1.02]), (mine, [1.02, 1.02, 1.02]),
                     (round(mine + 0.35, 2), [0.97, 1.1, 0.97], 'easeOutBack'), (ready, [1.02, 1.02, 1.02]), (round(ready + 0.62, 2), [1.07, 0.98, 1.07], 'easeOutQuad'), (round(r2 + 0.15, 2), [0.95, 1.1, 0.95], 'easeOutBack'), (spin, [1.02, 1.02, 1.02]), (round(snap - 0.1, 2), [1.04, 0.98, 1.04]),
                     (round(snap + 0.1, 2), [0.96, 1.07, 0.96], 'easeOutQuad'), (round(snap + 0.4, 2), [1.02, 1.02, 1.02])], 'lin')
    return a


def pumps(t0, t1, s):
    """Fists pumped at the stands, one arm then the other, every 0.6 s from t0 to t1."""
    keys, t = [], t0 + 0.3
    while t + 0.15 < t1:
        keys += [(round(t, 2), [-150, 0, 50 * s]), (round(t + 0.15, 2), [-175, 0, 30 * s])]
        t += 0.6
    return keys


@clean(('rl', 'call', 'far', 0.1, 'turn', 0.0, 5))
def b_p2_notice():
    """Still pointing. "Maestro?": sweetly, bent to them, his hand open. "...MAESTRO?!", both of them round his mouth. He turns round to us, a smile, two fists on his hips
    (call.turn); what he thinks of it comes out of the top of his head (call.fume)."""
    S = lambda q, d=0.0: round(call(q, 'notice') + d, 2)
    end, ask, far, turn, fume = S('notice_end'), S('ask'), S('far'), S('turn'), S('fume')
    a = B('p2_notice', end, 'hold')
    a.rot('arm_r', [(0, POINT_R), (round(ask - 0.35, 2), POINT_R), (round(ask + 0.15, 2), [-58, -10, 44], 'easeInOutSine'), (round(far - 0.05, 2), [-60, -10, 46]), (round(far + 0.2, 2), CUP_R, 'easeOutBack'), (round(turn - 0.1, 2), CUP_R), (round(turn + 0.45, 2), FIST_R, 'easeInOutSine'), (end, FIST_R)], 'lin')
    a.rot('arm_l', [(0, [8, 0, -38]), (round(far - 0.1, 2), [4, 0, -34]), (round(far + 0.2, 2), CUP_L, 'easeOutBack'), (round(turn - 0.1, 2), CUP_L), (round(turn + 0.45, 2), FIST_L, 'easeInOutSine'), (end, FIST_L)], 'lin')
    stretch(a, 'arm_r', [(0, 1.6), (round(ask - 0.35, 2), 1.6), (round(ask + 0.15, 2), 1.25), (round(far + 0.2, 2), 1.25), (round(turn - 0.1, 2), 1.25), (round(turn + 0.45, 2), 1)])
    stretch(a, 'arm_l', [(0, 1), (round(far - 0.1, 2), 1), (round(far + 0.2, 2), 1.25), (round(turn - 0.1, 2), 1.25), (round(turn + 0.45, 2), 1)])
    a.rot('torso', [(0, [3, 0, 1]), (round(ask - 0.3, 2), [2, 0, 0]), (round(ask + 0.2, 2), [13, 0, 9], 'easeInOutSine'), (round(far - 0.1, 2), [12, 0, 10]), (round(far + 0.15, 2), [-6, 0, 0], 'easeOutQuad'), (round(far + 0.4, 2), [9, 0, 0], 'easeOutExpo'), (round(turn - 0.1, 2), [8, 0, 0]),
                    (round(turn + 0.45, 2), [-3, 0, -3], 'easeInOutSine'), (fume, [-2, 0, -3]), (round(fume + 0.12, 2), [-6, 0, 0], 'easeOutQuad'), (round(end - 0.2, 2), [-5, 0, 0]), (end, [2, 0, 0], 'easeInOutSine')], 'lin')
    a.rot('leg_r', [(0, [0, 0, 6]), (end, [0, 0, 6])], 'lin')
    a.rot('leg_l', [(0, [0, 0, -6]), (end, [0, 0, -6])], 'lin')
    a.scale('body', [(0, [1.02, 1.02, 1.02]), (round(far + 0.1, 2), [1.02, 1.02, 1.02]), (round(far + 0.35, 2), [1.06, 1.06, 1.06], 'easeOutQuad'), (turn, [1.02, 1.02, 1.02]), (fume, [1.02, 1.02, 1.02]), (round(fume + 0.12, 2), [1.1, 0.96, 1.1], 'easeOutQuad'), (round(fume + 0.45, 2), [1.03, 1.02, 1.03]), (end, [1.02, 1.02, 1.02])], 'lin')
    return a


@clean()
def b_p2_march():
    """Over to them, in his own time, and the big spatula comes out from behind him and goes over his shoulder on the way (0.35 s); there (call.there), a look down at the
    one in front."""
    S = lambda q, d=0.0: round(call(q, 'march') + d, 2)
    end, there = S('march_end'), S('there')
    a = B('p2_march', end, 'hold')
    a.scale('big_spatula', [(0, HIDDEN), (0.34, HIDDEN), (0.36, SHOWN), (end, SHOWN)], 'lin')
    n, half = int(round(there / 0.34)), there / round(there / 0.34)
    legs = lambda s: [(0, [0, 0, 6 * s])] + [(round(half * (i + 0.5), 2), [(-36 if (i % 2 == 0) == (s > 0) else 26), 0, 4 * s]) for i in range(n)] + [(round(there + 0.1, 2), [0, 0, 6 * s]), (end, [0, 0, 6 * s])]
    a.rot('leg_r', legs(1))
    a.rot('leg_l', legs(-1))
    a.pos('root', [(0, [0, 0, 0])] + [q for i in range(n) for q in ((round(half * (i + 0.5), 2), [0, -0.5, 0]), (round(half * (i + 1), 2), [0, 0.9, 0]))] + [(round(there + 0.15, 2), [0, 0, 0]), (end, [0, 0, 0])])
    a.rot('arm_r', [(0, FIST_R), (0.3, [42, 0, 30], 'easeInOutSine'), (0.4, [40, 0, 40]), (0.8, SHOULDER, 'easeOutBack'), (end, SHOULDER)], 'lin')
    stretch(a, 'arm_r', [(0, 1), (0.8, 1.15), (end, 1.15)])
    a.rot('big_spatula', [(0, [0, 0, 0]), (end, [0, 0, 0])], 'lin')
    a.rot('arm_l', [(0, FIST_L), (0.35, [-10, 0, -24], 'easeInOutSine')] + [(round(half * (i + 0.5), 2), [(-34 if i % 2 == 0 else 24), 0, -22]) for i in range(2, n)] + [(round(there + 0.15, 2), [-6, 0, -26]), (end, [-6, 0, -26])], 'lin')
    a.rot('torso', [(0, [2, 0, 0]), (0.4, [5, 0, 0])] + [(round(half * (i + 0.5), 2), [5, 0, 4 if i % 2 else -4]) for i in range(2, n)] + [(there, [4, 0, 0]), (round(there + 0.4, 2), [20, 0, 5], 'easeInOutSine'), (end, [22, 0, 6])], 'lin')
    return a


@clean()
def b_p2_wake():
    """He looks at him, his head on one side. The big spatula goes up, all the way, and waits there; down on the singer's head (call.whack: BONK, the whole arm of it) and
    back up off it, twice. He gives them room, two steps back, while they come to (call.jolt); "WAKE UP, you lazy bums!", the spatula at each of them; "We have an
    AUDIENCE!" (call.house): the whole house, on the end of his other arm; and back over his shoulder."""
    S = lambda q, d=0.0: round(call(q, 'wake') + d, 2)
    end, hit, jolt, yell, house, sore = S('wake_end'), S('whack'), S('jolt'), S('yell'), S('house'), S('sore')
    a = B('p2_wake', end, 'hold')
    a.scale('big_spatula', [(0, SHOWN)], 'lin')
    back = [round(jolt + 0.2 + 0.3 * i, 2) for i in range(4)]
    a.rot('leg_r', [(0, [0, 0, 6]), (round(hit - 0.2, 2), [8, 0, 6]), (hit, [-22, 0, 6], 'easeInExpo'), (round(hit + 0.4, 2), [0, 0, 6]), (back[0], [0, 0, 6]), (back[1], [26, 0, 5]), (back[2], [-14, 0, 5]), (back[3], [0, 0, 6]), (end, [0, 0, 6])], 'lin')
    a.rot('leg_l', [(0, [0, 0, -6]), (round(hit - 0.2, 2), [-10, 0, -6]), (hit, [20, 0, -6], 'easeInExpo'), (round(hit + 0.4, 2), [0, 0, -6]), (back[0], [0, 0, -6]), (back[1], [-14, 0, -5]), (back[2], [26, 0, -5]), (back[3], [0, 0, -6]), (end, [0, 0, -6])], 'lin')
    high = [-206, 6, 16]
    jab = [(yell, [-150, -10, 30])]
    for i, (d, r) in enumerate(((0.6, [-86, -26, 14]), (0.85, [-112, -10, 22]), (1.05, [-86, 6, 26]), (1.3, [-112, 0, 26]), (1.5, [-84, 22, 30]), (1.8, [-112, 0, 28]))):
        jab.append((round(yell + d, 2), r, 'easeOutQuad'))
    a.rot('arm_r', [(0, SHOULDER), (round(hit - 0.75, 2), SHOULDER), (round(hit - 0.35, 2), high, 'easeInOutSine'), (round(hit - 0.12, 2), [-210, 6, 15]), (hit, [-78, 0, 4], 'easeInExpo'), (round(hit + 0.17, 2), [-112, 0, 8], 'easeOutQuad'), (round(hit + 0.32, 2), [-84, 0, 6], 'easeInQuad'),
                    (round(hit + 0.46, 2), [-100, 0, 8], 'easeOutQuad'), (round(hit + 0.8, 2), [-150, -10, 30], 'easeInOutSine')] + jab + [(round(house - 0.05, 2), [-110, 0, 28]), (round(house + 0.4, 2), SHOULDER, 'easeInOutSine'), (end, SHOULDER)], 'lin')
    stretch(a, 'arm_r', [(0, 1.15), (round(hit - 0.35, 2), 1.3), (hit, 1.75, 'easeInExpo'), (round(hit + 0.17, 2), 1.55), (round(hit + 0.32, 2), 1.7), (round(hit + 0.8, 2), 1.3), (yell, 1.3), (round(yell + 0.6, 2), 1.45), (round(house - 0.05, 2), 1.35), (round(house + 0.4, 2), 1.15)])
    a.rot('big_spatula', [(0, [0, 0, 0]), (round(hit - 0.12, 2), [-14, 0, 0]), (hit, [16, 0, 0], 'easeInExpo'), (round(hit + 0.17, 2), [-10, 0, 0]), (round(hit + 0.32, 2), [8, 0, 0]), (round(hit + 0.5, 2), [0, 0, 0]), (end, [0, 0, 0])], 'lin')
    a.rot('arm_l', [(0, [-6, 0, -26]), (round(hit - 0.3, 2), [-26, 0, -44], 'easeInOutSine'), (hit, [14, 0, -56], 'easeInExpo'), (round(hit + 0.7, 2), [-6, 0, -30], 'easeInOutSine'), (yell, FIST_L, 'easeInOutSine'), (round(house - 0.05, 2), FIST_L), (round(house + 0.25, 2), [-60, 0, -112], 'easeOutBack'),
                    (round(sore - 0.1, 2), [-54, 0, -116]), (end, FIST_L, 'easeInOutSine')], 'lin')
    stretch(a, 'arm_l', [(0, 1), (round(house - 0.05, 2), 1), (round(house + 0.25, 2), 1.55), (round(sore - 0.1, 2), 1.55), (end, 1)])
    a.rot('torso', [(0, [22, 0, 6]), (round(hit - 0.85, 2), [20, 0, 12], 'easeInOutSine'), (round(hit - 0.35, 2), [-20, 8, 0], 'easeInOutSine'), (round(hit - 0.12, 2), [-22, 8, 0]), (hit, [34, -4, 0], 'easeInExpo'), (round(hit + 0.17, 2), [24, -2, 0]), (round(hit + 0.8, 2), [6, 0, 0], 'easeInOutSine'),
                    (yell, [-4, 0, 0]), (round(yell + 0.6, 2), [15, 9, 0], 'easeOutQuad'), (round(yell + 0.85, 2), [8, 4, 0]), (round(yell + 1.05, 2), [15, 0, 0], 'easeOutQuad'), (round(yell + 1.3, 2), [8, -4, 0]), (round(yell + 1.5, 2), [15, -9, 0], 'easeOutQuad'), (round(house - 0.05, 2), [4, 0, 0]),
                    (round(house + 0.25, 2), [-9, -14, -6], 'easeOutBack'), (round(sore - 0.1, 2), [-7, -14, -6]), (end, [0, 0, 0], 'easeInOutSine')], 'lin')
    a.pos('root', [(0, [0, 0, 0]), (round(hit - 0.35, 2), [0, 1.8, 0], 'easeInOutSine'), (hit, [0, -1.6, 0], 'easeInExpo'), (round(hit + 0.25, 2), [0, 0, 0]), (back[0], [0, 0, 0]), (back[1], [0, 0.8, 0]), (back[2], [0, 0.2, 0]), (back[3], [0, 0, 0]), (end, [0, 0, 0])], 'lin')
    a.scale('body', [(0, [1.02, 1.02, 1.02]), (round(hit - 0.3, 2), [0.93, 1.11, 0.93], 'easeInOutSine'), (hit, [1.18, 0.86, 1.18], 'easeInExpo'), (round(hit + 0.25, 2), [0.98, 1.04, 0.98]), (round(hit + 0.45, 2), [1.02, 1.02, 1.02]), (yell, [1.03, 1.03, 1.03]), (round(yell + 0.6, 2), [1.08, 1.1, 1.08], 'easeOutQuad'),
                     (house, [1.05, 1.05, 1.05]), (round(house + 0.25, 2), [1.02, 1.1, 1.02], 'easeOutBack'), (end, [1.02, 1.02, 1.02])], 'lin')
    return a


@clean()
def b_p2_wait():
    """Round to us, all manners: "One moment, amigo" (a finger); "Just ONE moment" (the same finger). His fists on his hips (folded, they were over his mouth), a foot going (call.tap), a look at a watch he has never
    had; a snore (call.snore), and the foot stops. "Oh, NO!!!" (call.oh), and he is on his way before it is out."""
    S = lambda q, d=0.0: round(call(q, 'wait') + d, 2)
    end, m, tap, snore, oh = S('wait_end'), S('moment'), S('tap'), S('snore'), S('oh')
    done = S('hats')
    a = B('p2_wait', end, 'hold')
    one, on = [-134, 0, 30], round(tap - 0.4, 2)
    a.rot('arm_r', [(0, [-10, 0, 26]), (round(m - 0.1, 2), [-12, 0, 28]), (round(m + 0.35, 2), one, 'easeOutBack'), (round(m + 1.25, 2), [-130, 0, 32]), (round(m + 1.5, 2), [-118, 0, 40]), (round(m + 1.72, 2), [-138, 0, 26], 'easeOutBack'), (round(done - 0.2, 2), [-134, 0, 28]), (round(done + 0.3, 2), FIST_R, 'easeInOutSine'),
                    (round(oh + 0.25, 2), FIST_R), (round(oh + 0.6, 2), [-26, 0, 30], 'easeInOutSine'), (round(oh + 0.85, 2), [28, 0, 24]), (round(oh + 1.1, 2), [-34, 0, 24]), (end, FIST_R, 'easeInOutSine')], 'lin')
    a.rot('arm_l', [(0, FIST_L), (round(done - 0.2, 2), FIST_L), (round(done + 0.3, 2), FIST_L, 'easeInOutSine'), (round(tap + 0.1, 2), FIST_L), (round(tap + 0.35, 2), [-74, 0, -44], 'easeInOutSine'), (round(snore + 0.1, 2), [-74, 0, -44]), (round(snore + 0.5, 2), FIST_L, 'easeInOutSine'), (round(oh + 0.25, 2), FIST_L),
                    (round(oh + 0.6, 2), [22, 0, -26], 'easeInOutSine'), (round(oh + 0.85, 2), [-34, 0, -24]), (round(oh + 1.1, 2), [28, 0, -24]), (end, FIST_L, 'easeInOutSine')], 'lin')
    stretch(a, 'arm_r', [(0, 1), (round(m - 0.1, 2), 1), (round(m + 0.35, 2), 1.3), (round(done - 0.2, 2), 1.3), (round(done + 0.3, 2), 1.25), (round(oh + 0.25, 2), 1.25), (round(oh + 0.6, 2), 1)])
    stretch(a, 'arm_l', [(0, 1), (round(done - 0.2, 2), 1), (round(done + 0.3, 2), 1.25), (round(tap + 0.35, 2), 1.35), (round(snore + 0.5, 2), 1.25), (round(oh + 0.25, 2), 1.25), (round(oh + 0.6, 2), 1)])
    foot = [(0, [0, 0, 6])]
    t = on
    while t < snore - 0.05:
        foot += [(round(t, 2), [-18, 0, 6]), (round(t + 0.12, 2), [0, 0, 6], 'easeInQuad'), (round(t + 0.2, 2), [0, 0, 6])]
        t += 0.4
    walk = [round(oh + 0.45 + 0.22 * i, 2) for i in range(4)]
    a.rot('leg_r', foot + [(walk[0], [0, 0, 6]), (walk[1], [-38, 0, 4]), (walk[2], [28, 0, 4]), (walk[3], [-20, 0, 4]), (end, [0, 0, 6])], 'lin')
    a.rot('leg_l', [(0, [0, 0, -6]), (walk[0], [0, 0, -6]), (walk[1], [28, 0, -4]), (walk[2], [-38, 0, -4]), (walk[3], [20, 0, -4]), (end, [0, 0, -6])], 'lin')
    a.rot('torso', [(0, [0, 0, 0]), (round(m - 0.1, 2), [0, 0, 0]), (round(m + 0.3, 2), [9, 0, 6], 'easeInOutSine'), (round(m + 1.2, 2), [7, 0, 5]), (round(m + 1.7, 2), [10, 0, -5], 'easeInOutSine'), (round(done - 0.2, 2), [8, 0, -4]), (round(done + 0.4, 2), [-4, 0, 0], 'easeInOutSine'), (round(tap + 0.1, 2), [-4, 0, -3]),
                    (round(tap + 0.4, 2), [9, 5, 2], 'easeInOutSine'), (round(snore + 0.05, 2), [9, 5, 2]), (round(snore + 0.45, 2), [-2, 0, 0], 'easeInOutSine'), (oh, [-3, 0, 0]), (round(oh + 0.25, 2), [-10, 0, 0], 'easeOutBack'), (round(oh + 0.6, 2), [10, 0, 3], 'easeInOutSine'), (round(oh + 0.85, 2), [10, 0, -3]), (end, [4, 0, 0], 'easeInOutSine')], 'lin')
    a.scale('body', [(0, [1.02, 1.02, 1.02]), (oh, [1.02, 1.02, 1.02]), (round(oh + 0.2, 2), [0.94, 1.1, 0.94], 'easeOutBack'), (round(oh + 0.6, 2), [1.02, 1.02, 1.02])], 'lin')
    return a


@clean(('rl', 'call', 'boot', 0.7, 'boot', 1.3, 5))
def b_p2_kick():
    """From down on the sand, his fists on his hips, bent to it: "YOU TOO, GORDO!!!"; two steps and a jump (the entity's) and the boot goes in (call.boot). He looks at that; one
    hand off the other; and leaves them to it."""
    S = lambda q, d=0.0: round(call(q, 'kick') + d, 2)
    end, too, k = S('kick_end'), S('too'), S('boot')
    run = round(k - 0.42, 2)
    a = B('p2_kick', end, 'hold')
    a.rot('leg_r', [(0, [0, 0, 6]), (run, [0, 0, 6]), (round(run + 0.12, 2), [-30, 0, 4]), (round(k - 0.12, 2), [46, 0, 2], 'easeOutQuad'), (k, [-98, 0, 0], 'easeOutExpo'), (round(k + 0.28, 2), [-84, 0, 0]), (round(k + 0.62, 2), [0, 0, 6], 'easeInOutSine'), (end, [0, 0, 6])], 'lin')
    a.rot('leg_l', [(0, [0, 0, -6]), (run, [0, 0, -6]), (round(run + 0.12, 2), [30, 0, -4]), (round(k - 0.12, 2), [-24, 0, -4]), (k, [14, 0, -4]), (round(k + 0.62, 2), [0, 0, -6], 'easeInOutSine'), (end, [0, 0, -6])], 'lin')
    a.rot('torso', [(0, [4, 0, 0]), (round(too + 0.45, 2), [-6, 0, 0], 'easeInOutSine'), (round(too + 0.72, 2), [18, 0, 0], 'easeOutExpo'), (round(run - 0.05, 2), [15, 0, 0]), (round(k - 0.12, 2), [12, 0, 0]), (k, [-24, 0, 0], 'easeOutExpo'), (round(k + 0.28, 2), [-20, 0, 0]), (round(k + 0.65, 2), [2, 0, 0], 'easeInOutSine'), (end, [0, 0, 0])], 'lin')
    clap = [round(k + 0.75 + 0.16 * i, 2) for i in range(4)]
    a.rot('arm_r', [(0, FIST_R), (round(run - 0.05, 2), FIST_R), (round(k - 0.12, 2), [-40, 0, 40]), (k, [24, 0, 78], 'easeOutExpo'), (round(k + 0.3, 2), [20, 0, 70]), (clap[0], [-58, -28, 6], 'easeInOutSine'), (clap[1], [-72, -30, 4]), (clap[2], [-56, -28, 6]), (clap[3], [-72, -30, 4]), (round(clap[3] + 0.35, 2), [-10, 0, 26], 'easeInOutSine'), (end, [-10, 0, 26])], 'lin')
    a.rot('arm_l', [(0, FIST_L), (round(run - 0.05, 2), FIST_L), (round(k - 0.12, 2), [20, 0, -40]), (k, [-50, 0, -84], 'easeOutExpo'), (round(k + 0.3, 2), [-44, 0, -76]), (clap[0], [-72, 28, -6], 'easeInOutSine'), (clap[1], [-56, 30, -4]), (clap[2], [-72, 28, -6]), (clap[3], [-56, 30, -4]), (round(clap[3] + 0.35, 2), [-10, 0, -26], 'easeInOutSine'), (end, [-10, 0, -26])], 'lin')
    stretch(a, 'arm_r', [(0, 1), (k, 1.2), (clap[0], 1.15), (round(clap[3] + 0.35, 2), 1)])
    stretch(a, 'arm_l', [(0, 1), (k, 1.2), (clap[0], 1.15), (round(clap[3] + 0.35, 2), 1)])
    a.pos('root', [(0, [0, 0, 0]), (end, [0, 0, 0])], 'lin')
    a.scale('body', [(0, [1.02, 1.02, 1.02]), (round(too + 0.45, 2), [1.0, 1.05, 1.0]), (round(too + 0.72, 2), [1.1, 0.98, 1.1], 'easeOutExpo'), (round(run - 0.05, 2), [1.04, 1.02, 1.04]), (round(k - 0.12, 2), [1.08, 0.92, 1.08]), (k, [0.94, 1.1, 0.94], 'easeOutExpo'), (round(k + 0.4, 2), [1.02, 1.02, 1.02])], 'lin')
    return a


@clean()
def b_p2_count():
    """BossState.P2_COUNT (112 t): his back to them, his eyes shut, as the singer counts (voice/singer.json: at half time, about 1.8 / 2.7 / 3.7 / 4.6 s). Two hands up, as if
    there were a stick in one of them; a little lower on each number; and on the downbeat (5.6) both fists at the sky."""
    voice = json.load(open(os.path.join(ROOT, 'src/main/resources/assets/papon/voice/singer.json'), encoding='utf-8'))['count']
    D = round(len(voice['env']) / voice['rate'], 2)
    a = B('p2_count', D, 'hold')
    words = [round(w, 2) for w in voice['words']]
    t = [(0, [0, 0, 0]), (0.9, [-6, 0, 0], 'easeInOutSine')]
    for i, c in enumerate(words):
        t += [(round(c - 0.14, 2), [-8, 0, 0]), (round(c + 0.05, 2), [5 + i, 0, (3 if i % 2 else -3)], 'easeInQuad'), (round(c + 0.42, 2), [-3, 0, 0], 'easeInOutSine')]
    a.rot('torso', t + [(round(D - 0.3, 2), [12, 0, 0], 'easeInOutSine'), (D, [-18, 0, 0], 'easeOutBack')], 'lin')
    for arm, s in (('arm_r', 1), ('arm_l', -1)):
        keys = [(0, [-10, 0, 26 * s]), (0.3, [-10, 0, 26 * s]), (1.0, [-128, 0, 50 * s], 'easeInOutSine')]
        for c in words:
            keys += [(round(c - 0.14, 2), [-138, 0, 52 * s], 'easeInOutSine'), (round(c + 0.05, 2), [-104, 0, 58 * s], 'easeInQuad'), (round(c + 0.42, 2), [-124, 0, 54 * s], 'easeInOutSine')]
        a.rot(arm, keys + [(round(D - 0.3, 2), [-60, 0, 40 * s], 'easeInOutSine'), (D, [-170, 0, 30 * s], 'easeOutBack')], 'lin')
        stretch(a, arm, [(0, 1), (0.3, 1), (1.0, 1.25), (round(D - 0.3, 2), 1.2), (D, 1.4)])
    a.rot('leg_r', [(0, [0, 0, 6])], 'lin')
    a.rot('leg_l', [(0, [0, 0, -6])], 'lin')
    a.scale('body', [(0, [1.02, 1.02, 1.02]), (round(D - 0.3, 2), [1.05, 0.96, 1.05]), (D, [0.96, 1.08, 0.96], 'easeOutBack')], 'lin')
    return a


def b_p2_groove():
    """1.88 s loop (a bar of the song). Grooving to the guitar: a bounce on every beat, the shoulders
    rolling, his head going."""
    bar = 1.882
    beat = bar / 4
    a = B('p2_groove', bar, True)
    a.pos('root', [k for i in range(4) for k in ((round(i * beat, 3), [0, 0, 0]), (round(i * beat + beat / 2, 3), [0, 1.0, 0]))] + [(bar, [0, 0, 0])])
    a.rot('torso', [(0, [6, 0, -6]), (beat, [0, 0, 0]), (2 * beat, [6, 0, 6]), (3 * beat, [0, 0, 0]), (bar, [6, 0, -6])])
    for arm, sgn in (('arm_r', 1), ('arm_l', -1)):
        a.rot(arm, [(0, [-30, 0, 20 * sgn]), (2 * beat, [-10, 0, 30 * sgn]), (bar, [-30, 0, 20 * sgn])])
    a.rot('leg_r', [(0, [0, 0, 0]), (beat * 0.5, [-12, 0, 0]), (beat, [0, 0, 0]), (bar, [0, 0, 0])])
    return a


# what the arms are not in: the hands are keyed by where they are (fight_body.hands), with their own follow-through
class Aura:
    """His arms in scene 3, all four clips of it: each a turn, a reach and how far forward the shoulder comes, there at a time; they swing from the shoulder, as in the
    entrance. An arm goes up by Z, out from the shoulder (X swings it forward and over, and Z then leans it in through his head)."""
    REST, HEART, HIP, WIDE = ([-10, 0, 20], 1, 0), ([-78, -50, 0], 1.3, 6), ([16, 34, 58], 1, 0), ([-26, 0, 104], 1.8, 0)
    THROWN, OPEN, HIGH, LOW, LIPS = ([-22, 0, 136], 1.85, 0), ([-40, 10, 40], 1.1, 0), ([-10, 0, 138], 1.95, 0), ([-34, 0, 46], 1.25, 0), ([-74, -50, 0], 1.25, 7)
    IN, EAR, AWAY, BACKSWING = ([-62, -44, 0], 1.15, 6), ([-20, 0, 138], 1.6, 0), ([-150, 0, -12], 1.55, 0), ([-8, 0, 44], 1.1, 0)

    def __init__(self, a):
        self.a, self.r, self.l = a, [], []

    def to(self, t, right=None, left=None, ease='easeInOutSine'):
        """{@code left} is given as a right arm's: it is mirrored here."""
        if right is not None:
            self.r.append((round(t, 3), right, ease))
        if left is not None:
            self.l.append((round(t, 3), ([left[0][0], -left[0][1], -left[0][2]], left[1], left[2]), ease))

    def done(self):
        for n, ks in (('arm_r', self.r), ('arm_l', self.l)):
            ks.sort(key=lambda k: k[0])
            self.a.rot(n, [(t, v[0], e) for t, v, e in ks], 'lin')
            self.a.pos(n, [(t, [0, 0, -v[2]], e) for t, v, e in ks], 'lin')
            stretch(self.a, n, [(t, v[1], e) for t, v, e in ks])


# (the song's: 32 beats of the guitar's intro)
AURA_BEAT = (beat('aura.solo', 307) - beat('aura.drop', 0)) / 32


def b_p2_apology():
    """BossState.P2_APOLOGY (beats apology.*; boss/AuraScene has the clock). He strolls over (the entity walks him), a hand on his heart and a little bow on "My
    apologies, amigo"; both hands thrown up on "Such POOR hospitality"; an open hand for "making my guest wait like that". And then he hears them: his chin comes up,
    he turns to face the house, and gathers himself, down, for the first trumpet."""
    ln, poor, guest, end = beat('apology.line', 28), beat('apology.poor', 71), beat('apology.guest', 106), beat('aura.drop', 161)
    a = B('p2_apology', end, 'hold')
    IO, OUT, IN, A = 'easeInOutSine', 'easeOutQuad', 'easeInQuad', Aura
    steps = [(round(i * .42, 2), [22 if i % 2 else -22, 0, 0]) for i in range(5)]
    a.rot('leg_r', steps + [(2.1, [0, 0, 0]), (end - .75, [0, 0, 0]), (end - .1, [0, 0, 10], IO), (end, [0, 0, 10])], 'lin')
    a.rot('leg_l', [(tt, [-v[0], 0, 0]) for tt, v in steps] + [(2.1, [0, 0, 0]), (end - .75, [0, 0, 0]), (end - .1, [0, 0, -10], IO), (end, [0, 0, -10])], 'lin')
    h = Aura(a)
    h.to(0, A.REST, A.REST), h.to(ln, A.REST), h.to(ln + .5, A.HEART), h.to(poor - .3, A.HEART, A.REST)
    h.to(poor - .12, ([-50, -20, 30], 1.1, 4), ([-34, -10, 30], 1.0, 0)), h.to(poor + .2, A.THROWN, A.THROWN, 'easeOutBack'), h.to(guest - .3, ([-26, 0, 128], 1.8, 0), ([-26, 0, 128], 1.8, 0))
    h.to(guest + .2, A.OPEN, ([-50, -20, 50], 1.25, 0)), h.to(guest + 1.25, ([-46, 10, 46], 1.15, 0), ([-50, -20, 50], 1.25, 0)), h.to(end - .95, A.HIP, A.HIP), h.to(end - .5, A.HIP, A.HIP)
    h.to(end - .12, A.IN, A.IN), h.to(end, ([-76, -46, 0], 1.12, 6), ([-76, -46, 0], 1.12, 6))
    h.done()
    a.rot('torso', [(round(i * .42, 2), [5, 0, 2.5 if i % 2 else -2.5], IO) for i in range(4)] + [(ln + .35, [8, 0, 0], IO), (ln + .8, [22, 0, 5], IO), (poor - .4, [18, 0, 5], IO), (poor - .12, [20, 0, 2], IO), (poor + .2, [-10, 0, 0], 'easeOutBack'),
                    (guest - .3, [-8, 0, 0]), (guest + .2, [3, 0, -6], IO), (guest + 1.25, [2, 0, -6]), (end - .95, [-7, 0, 0], IO), (end - .5, [-9, 0, 0]), (end - .08, [20, 0, 0], IO), (end, [21, 0, 0])], 'lin')
    a.rot('root', [(0, [0, 0, 0]), (end, [0, 0, 0])], 'lin')
    a.pos('root', [(0, [0, 0, 0]), (poor - .12, [0, 0, 0]), (poor + .1, [0, .8, 0], OUT), (poor + .3, [0, 0, 0], IN), (end - .5, [0, 0, 0]), (end - .08, [0, -1.6, 0], IO), (end, [0, -1.7, 0])], 'lin')
    a.scale('body', [(0, [1, 1, 1]), (end - .95, [1, 1, 1]), (end - .5, [1.04, 1.05, 1.04], IO), (end - .05, [1.08, .9, 1.08], IO), (end, [1.08, .9, 1.08])], 'lin')
    for brow in ('brow_r', 'brow_l'):
        a.pos(brow, [(0, [0, 0, 0])], 'lin').rot(brow, [(0, [0, 0, 0])], 'lin')
    return a


def b_p2_hype():
    """BossState.P2_HYPE (beats aura.drop to aura.solo). The first trumpet, and he lets them have all of him; a hand to his ear, "Listen to them"; the hand on his
    heart, the other out to all of it: "They LOVE me". Once round the house (the entity turns, his feet step it on the beat): one arm high and waving, then the other, a
    kiss for the ones in the middle; OLE, both; down, palms to the sand, and up with every one of them; WILD, and he stands there in it."""
    T = lambda k, more=0.0: beat('aura.' + k, 0) - beat('aura.drop', 0) + more
    ear, listen, circle, sea, ole, play, gather, wild, boom, end = (T(k) for k in ('ear', 'listen', 'circle', 'sea', 'ole', 'play', 'gather', 'wild', 'boom', 'solo'))
    a = B('p2_hype', end, 'hold')
    IO, OUT, IN, BK, A, b_ = 'easeInOutSine', 'easeOutQuad', 'easeInQuad', 'easeOutBack', Aura, AURA_BEAT
    h = Aura(a)
    h.to(0, ([-76, -46, 0], 1.12, 6), ([-76, -46, 0], 1.12, 6)), h.to(.14, A.HIGH, A.HIGH, OUT)
    for i in range(1, 5):                                              # and again, and again: on the beat
        h.to(i * b_ - .1, ([-20, 0, 118], 1.85, 0), ([-20, 0, 118], 1.85, 0)), h.to(i * b_ + .1, A.HIGH, A.HIGH, OUT)
    h.to(ear - .1, A.LOW, A.HIP), h.to(ear + .22, A.EAR, None, BK), h.to(listen + .9, ([-20, 0, 135], 1.62, 0), A.HIP)
    h.to(listen + 1.25, ([-48, -46, 0], 1.2, 6), A.WIDE), h.to(circle - .1, ([-48, -46, 0], 1.2, 6), ([-26, 0, 112], 1.85, 0)), h.to(circle + .3, A.HIGH, A.LOW)
    # a wave is from side to side, twice a beat and a half; the arm that is not waving lies open on the air
    wave = lambda i: ([-12, 0, 122 if i % 2 else 141], 1.95, 0)
    open_ = lambda i: ([-28, 0, 88 + 6 * (i % 2)], 1.7, 0)
    n = int((sea - circle - .5) / (b_ * .75))
    for i in range(n):
        h.to(circle + .3 + (i + 1) * b_ * .75, wave(i), open_(i))
    # blown to them, the whole arm of it; and the other hand waves
    h.to(sea + .15, A.LIPS, A.LOW), h.to(sea + .3, A.LIPS), h.to(sea + .55, A.WIDE, A.HIGH, BK)
    for i in range(int((ole - sea - .8) / (b_ * .6))):
        h.to(sea + .55 + (i + 1) * b_ * .6, open_(i), wave(i))
    h.to(ole - .12, A.LOW, A.LOW), h.to(ole + .12, A.HIGH, A.HIGH, OUT), h.to(ole + .45, ([-14, 0, 130], 1.9, 0), ([-14, 0, 130], 1.9, 0))
    i = 1
    while ole + .45 + (i + 1) * b_ < gather - .1:
        h.to(ole + .45 + i * b_ - .12, ([-18, 0, 112], 1.8, 0), ([-18, 0, 112], 1.8, 0)), h.to(ole + .45 + i * b_ + .1, A.HIGH, A.HIGH, OUT)
        i += 1
    # down. Wait. And up
    h.to(gather + .3, A.LOW, A.LOW), h.to(wild + .3, ([-44, 0, 50], 1.3, 0), ([-44, 0, 50], 1.3, 0)), h.to(boom - .32, ([-40, 0, 88], 1.6, 0), ([-40, 0, 88], 1.6, 0)), h.to(boom - .1, ([-34, 0, 70], 1.4, 0), ([-34, 0, 70], 1.4, 0), IN)
    h.to(boom + .1, ([-8, 0, 134], 2.0, 0), ([-8, 0, 134], 2.0, 0), OUT), h.to(boom + .55, A.HIGH, A.HIGH), h.to(boom + 1.2, ([-22, 0, 118], 1.95, 0), ([-22, 0, 118], 1.95, 0)), h.to(end, ([-26, 0, 108], 1.88, 0), ([-26, 0, 108], 1.88, 0))
    h.done()
    torso = [(0, [21, 0, 0]), (.14, [-20, 0, 0], OUT), (.5, [-14, 0, 0], IO), (1.0, [-16, 0, 3], IO), (1.6, [-14, 0, -3], IO), (ear - .1, [-4, 0, 0], IO), (ear + .25, [-3, -8, 10], BK), (listen + .9, [-4, -8, 12]), (listen + 1.25, [-9, 0, -4], IO), (circle - .1, [-11, 0, -4])]
    root, legs = [(0, [0, -1.7, 0]), (.14, [0, 3.2, 0], OUT), (.34, [0, -.6, 0], IN), (.5, [0, 0, 0], OUT)], [(0, [0, 0, 10]), (.2, [-6, 0, 16], OUT), (.36, [0, 0, 8], IN), (circle, [0, 0, 6])]
    for i in range(2, 9):
        if i * b_ > .6 and (i + .5) * b_ < ear:
            root += [(i * b_, [0, 0, 0], IN), ((i + .5) * b_, [0, 1.1, 0], OUT)]
    root += [(ear, [0, 0, 0], IN), (circle, [0, 0, 0])]
    # round: a step on every beat, his weight going over with it
    k, t = 0, circle + .05
    while t + b_ < gather:
        if not ole - .3 < t < ole + .5:
            root += [(t + b_ / 2, [0, .9, 0], OUT), (t + b_, [0, 0, 0], IN)]
        torso.append((t + b_ / 2, [-8, 4 if k % 2 else -4, 6 if k % 2 else -6], IO))
        legs += [(t + b_ / 2, [(-20 if k % 2 else 6), 0, 7], OUT), (t + b_, [0, 0, 6], IN)]
        k, t = k + 1, t + b_
    root += [(ole - .1, [0, -1.0, 0], IO), (ole + .12, [0, 2.6, 0], OUT), (ole + .32, [0, 0, 0], IN)]
    root += [(gather + .3, [0, -2.0, 0], IO), (wild + .3, [0, -2.0, 0]), (boom - .32, [0, -.6, 0], IO), (boom - .08, [0, -1.8, 0], IN), (boom + .14, [0, 4.4, 0], OUT), (boom + .38, [0, -.8, 0], IN), (boom + .55, [0, 0, 0], OUT), (end, [0, 0, 0])]
    torso += [(gather + .3, [17, 0, 0], IO), (wild + .3, [13, 0, 0]), (boom - .32, [2, 0, 0], IO), (boom - .08, [10, 0, 0], IN), (boom + .12, [-24, 0, 0], OUT), (boom + .6, [-17, 0, 0], IO), (boom + 1.2, [-15, 0, 3], IO), (end, [-15, 0, -2], IO)]
    legs += [(gather + .3, [-8, 0, 14], IO), (boom - .08, [-8, 0, 14]), (boom + .14, [-10, 0, 22], OUT), (boom + .4, [0, 0, 12], IN), (end, [0, 0, 10])]
    key = lambda l: sorted(((round(q[0], 3),) + tuple(q[1:]) for q in l), key=lambda q: q[0])
    a.rot('torso', key(torso), 'lin')
    a.pos('root', key(root), 'lin')
    a.rot('root', [(0, [0, 0, 0]), (end, [0, 0, 0])], 'lin')
    a.rot('leg_r', key(legs), 'lin')
    a.rot('leg_l', key([(q[0], [-q[1][0] if q[1][0] != -8 and q[1][0] != -10 and q[1][0] != -6 else q[1][0], 0, -q[1][2]]) + tuple(q[2:]) for q in legs]), 'lin')
    a.scale('body', [(0, [1.08, .9, 1.08]), (.14, [.95, 1.12, .95], OUT), (.36, [1.1, .93, 1.1], IN), (.6, [1.05, 1.04, 1.05], IO), (circle, [1.03, 1.03, 1.03], IO), (ole - .1, [1.06, .94, 1.06], IO), (ole + .12, [.96, 1.1, .96], OUT), (ole + .4, [1.04, 1.03, 1.04], IO),
                     (gather, [1, 1, 1]), (gather + .3, [1.07, .92, 1.07], IO), (boom - .32, [1, 1, 1], IO), (boom - .08, [1.1, .9, 1.1], IN), (boom + .12, [.95, 1.16, .95], OUT), (boom + .4, [1.12, .94, 1.12], IN), (boom + .7, [1.07, 1.06, 1.07], IO), (end, [1.05, 1.04, 1.05])], 'lin')
    for brow in ('brow_r', 'brow_l'):
        a.pos(brow, [(0, [0, 0, 0])], 'lin').rot(brow, [(0, [0, 0, 0])], 'lin')
    return a


def b_p2_rose():
    """BossState.P2_ROSE (beats aura.solo to aura.where). He has seen her (the entity turns him): his hands on his hips, his chin up, half a smile. Winds up, and round,
    once, on his heel (the entity's, AuraScene.spun); when his face comes back there is a rose in his teeth, one arm flung up, one hand on his hip. A wink. Out of his
    teeth, and up to her without looking where it goes: he knows."""
    import fight_body as FB
    T = lambda k, more=0.0: beat('aura.' + k, 0) - beat('aura.solo', 0) + more
    smirk, spin, land, wink, star, take, toss, got, faint, end = (T(k) for k in ('smirk', 'spin', 'land', 'wink', 'ting', 'take', 'toss', 'catch', 'faint', 'where'))
    a = B('p2_rose', end, 'hold')
    IO, OUT, IN, BK, A = 'easeInOutSine', 'easeOutQuad', 'easeInQuad', 'easeOutBack', Aura
    back = spin + .53                                                  # (his back is to us)
    a.vis('rose', False, [(take, True), (toss, False)])
    a.vis('rose_bite', False, [(back, True), (take, False)])
    h, side = Aura(a), ([-26, 0, 108], 1.88, 0)
    up = ([-12, 0, 137], 1.75, 0)
    h.to(0, side, side), h.to(.3, side, side), h.to(.85, A.HIP, A.HIP), h.to(spin - .05, A.HIP, A.HIP), h.to(spin + .12, ([-30, 0, 70], 1.4, 0), ([-30, 0, 70], 1.4, 0))
    # (his left stays on his hip: the rose is on that side)
    h.to(spin + .36, A.IN, A.HIP, IN), h.to(land - .16, A.IN, A.HIP)
    h.to(land + .06, up, A.HIP, BK), h.to(take - .3, up, A.HIP), h.to(take, A.LIPS), h.to(take + .08, A.LIPS)
    h.to(toss - .2, A.BACKSWING), h.to(toss + .05, A.AWAY, A.HIP, OUT), h.to(toss + .6, ([-138, 0, -14], 1.5, 0)), h.to(got + .3, A.HIP), h.to(end, A.HIP, A.HIP)
    h.done()
    UPRIGHT, TEETH = (-.3, .95, -.1), (.97, .03, -.2)
    FB.holds(a, 'rose', FB.turns(a, 'r', end), [(0, UPRIGHT), (take, TEETH), (take + .18, UPRIGHT), (toss - .12, (-.5, .8, .3)), (toss, (0, 1, -.1)), (end, UPRIGHT)], end)
    a.rot('rose_bite', [(0, [0, 14, 0]), (land, [0, 14, 8]), (land + .2, [0, 14, 0], IO), (wink, [0, 14, 0]), (star, [0, 14, -5], IO), (take, [0, 14, 0], IO), (end, [0, 14, 0])], 'lin')
    a.rot('torso', [(0, [-15, 0, -2]), (.3, [-12, 0, 0], IO), (.9, [-7, 0, 5], IO), (smirk, [-6, 0, 6]), (smirk + .5, [-8, -4, 9], IO), (spin - .15, [-7, -4, 8]), (spin + .12, [4, 26, 0], IO), (spin + .4, [2, -10, 0], IN), (land - .1, [0, -6, 0]),
                    (land + .08, [-13, 0, -9], BK), (wink - .1, [-11, 0, -8]), (star, [-8, 0, -14], IO), (take - .3, [-8, 0, -11], IO), (take, [0, 5, 0], IO), (toss - .2, [-5, 14, 4], IO), (toss + .08, [6, -10, 0], OUT), (toss + .7, [-7, 0, -4], IO), (got + .4, [-10, 0, 5], IO), (end, [-10, -12, 0], IO)], 'lin')
    a.pos('root', [(0, [0, 0, 0]), (spin - .05, [0, 0, 0]), (spin + .12, [0, -1.3, 0], IO), (spin + .36, [0, 1.4, 0], OUT), (land - .12, [0, 1.2, 0]), (land + .02, [0, -.9, 0], IN), (land + .25, [0, 0, 0], OUT), (toss - .1, [0, 0, 0]), (toss + .06, [0, .8, 0], OUT), (toss + .25, [0, 0, 0], IN), (end, [0, 0, 0])], 'lin')
    a.rot('root', [(0, [0, 0, 0]), (end, [0, 0, 0])], 'lin')
    a.rot('leg_r', [(0, [0, 0, 10]), (.8, [0, 0, 4], IO), (spin, [0, 0, 4]), (spin + .3, [-24, 0, 4], OUT), (land - .12, [-20, 0, 4]), (land + .03, [0, 0, 20], IN), (take, [0, 0, 18]), (toss + .3, [0, 0, 6], IO), (end, [0, 0, 0], IO)], 'lin')
    a.rot('leg_l', [(0, [0, 0, -10]), (.8, [0, 0, -4], IO), (land, [0, 0, -4]), (end, [0, 0, 0], IO)], 'lin')
    a.scale('body', [(0, [1.05, 1.04, 1.05]), (.9, [1, 1, 1], IO), (spin + .12, [1.07, .94, 1.07], IO), (spin + .4, [.94, 1.08, .94], OUT), (land - .1, [.95, 1.07, .95]), (land + .04, [1.09, .94, 1.09], IN), (land + .35, [1.05, 1.03, 1.05], IO), (take, [1, 1, 1], IO), (end, [1.03, 1.02, 1.03])], 'lin')
    # the finale's star, on the wink
    a.scale('star', [(0, [0, 0, 0]), (star - .01, [0, 0, 0]), (star + .16, [.85, .85, 1], 'easeOutBack'), (star + .34, [.7, .7, 1]), (star + .7, [0, 0, 0], 'easeInQuad'), (end, [0, 0, 0])], 'lin')
    a.rot('star', [(0, [0, 0, 0]), (star, [0, 0, -14]), (star + .7, [0, 0, 14]), (end, [0, 0, 14])], 'lin')
    for brow in ('brow_r', 'brow_l'):
        a.pos(brow, [(0, [0, 0, 0])], 'lin').rot(brow, [(0, [0, 0, 0])], 'lin')
    return a


def b_p2_resume():
    """BossState.P2_RESUME (beats resume.*: the line, then it holds until the singing starts). "Now...
    where... were we?": he turns back round to you on "Now...", cracks his knuckles in the pauses, and
    drops into his stance on "were we?"."""
    ln, end = beat('resume.line', 2), max(1.5, beat('resume.total', 60))
    talk = round(end - 0.4 - ln, 2)
    q = lambda f: round(ln + talk * f, 2)
    a = angry(B('p2_resume', end, 'hold'))
    a.rot('root', [(0, [0, 0, 0]), (end, [0, 0, 0])], 'lin')
    a.rot('torso', [(0, [-10, -12, 0]), (q(0.25), [0, 0, 0], 'easeInOutSine'), (q(0.72), [0, 0, 0]), (q(0.86), [14, 0, 0], 'easeOutBack'), (end, [12, 0, 0])], 'lin')
    c1, c2 = q(0.38), q(0.55)
    for arm, sgn in (('arm_r', 1), ('arm_l', -1)):
        cross = [16, 34 * sgn, 58 * sgn]              # (as b_p2_rose leaves him: hands on his hips)
        a.rot(arm, [(0, cross), (q(0.25), cross), (round(c1 - 0.1, 2), [-76, -36 * sgn, 0], 'easeInOutSine'), (c1, [-82, -40 * sgn, 0]),
                    (round(c2 - 0.1, 2), [-76, -36 * sgn, 0]), (c2, [-82, -40 * sgn, 0]),
                    (q(0.86), [-86, -16 * sgn, 0], 'easeOutBack'), (end, [-86, -16 * sgn, 0])], 'lin')
        a.pos(arm, [(0, [0, 0, 0]), (q(0.25), [0, 0, 0]), (c1, [0, 0, -6]), (c2, [0, 0, -6]), (q(0.86), [0, 0, -4]), (end, [0, 0, -4])], 'lin')
        stretch(a, arm, [(0, 1), (q(0.25), 1), (c1, 1.3), (q(0.86), 1.2), (end, 1.2)])
    for leg, sgn in (('leg_r', 1), ('leg_l', -1)):
        a.rot(leg, [(0, [0, 0, 0]), (q(0.72), [0, 0, 0]), (q(0.86), [-10, 0, 12 * sgn], 'easeOutBack'), (end, [-10, 0, 12 * sgn])], 'lin')
    a.pos('root', [(0, [0, 0, 0]), (q(0.72), [0, 0, 0]), (q(0.86), [0, -1.5, 0], 'easeOutBack'), (end, [0, -1.5, 0])], 'lin')
    a.sound(c1, 'crack').sound(c2, 'crack').sound(q(0.86), 'grunt')
    return a


def b_p2_solo():
    """3.0 s (BossState.P2_SOLO). The singer takes his solo and the boss cannot help himself: the left
    hand up an air-guitar neck, the right hand picking, head banging on every beat, a windmill on
    the big note (1.6 s), and a finger pointed at the stand: that's my band (2.5)."""
    beat = 1.882 / 4
    a = B('p2_solo', 3.0, 'hold')
    a.rot('arm_l', [(0, [-20, 0, -20]), (0.3, [-70, 40, -30], 'easeInOutSine'), (1.4, [-74, 40, -30]), (2.3, [-74, 40, -30]),
                    (2.5, [-100, 10, -10], 'easeOutBack'), (3.0, [-100, 10, -10])], 'lin')
    stretch(a, 'arm_l', [(0, 1), (0.3, 1.6), (2.3, 1.6), (2.5, 1.8), (3.0, 1.8)])
    picks = [(0, [-20, 0, 20]), (0.3, [-50, -40, 10], 'easeInOutSine')]
    t = 0.3
    while t < 1.35:
        picks += [(round(t + 0.06, 2), [-58, -40, 10]), (round(t + 0.12, 2), [-48, -40, 10])]
        t += 0.12
    picks += [(1.45, [-190, -10, 30], 'easeOutQuad'), (1.6, [-40, 0, 40], 'easeInQuad'), (1.75, [-20, 0, 30]), (2.3, [-30, 0, 24]),
              (3.0, [-30, 0, 24])]
    a.rot('arm_r', picks, 'lin')
    stretch(a, 'arm_r', [(0, 1), (0.3, 1.3), (1.4, 1.3), (1.6, 1.6), (1.8, 1.2), (3.0, 1.1)])
    bangs = [(0, [0, 0, 0])]
    t = 0.0
    while t + beat < 2.3:
        bangs += [(round(t + beat * 0.5, 3), [-10, 0, 0]), (round(t + beat, 3), [16, 0, 0], 'easeInQuad')]
        t += beat
    bangs += [(2.5, [4, 0, 0]), (3.0, [0, 0, 0])]
    a.rot('torso', bangs, 'lin')
    a.rot('root', [(0, [0, 0, 0]), (1.4, [0, 0, 0]), (1.6, [0, 0, -8]), (2.0, [0, 0, 4]), (2.4, [0, 0, 0]), (3.0, [0, 0, 0])])
    a.sound(1.6, 'whoosh').sound(2.5, 'chuckle')
    return a


COLISEUM = [b_p2_arrive_sky, b_p2_notice, b_p2_march, b_p2_wake, b_p2_wait, b_p2_kick, b_p2_count, b_p2_groove,
            b_p2_apology, b_p2_hype, b_p2_rose, b_p2_resume, b_p2_solo]

class F(Pinned):
    """The "form" controller (phase two, over the main animation): the fry wings, the crown, the
    butter and the blood. Shows them (the main animations pin them to 0) and moves them."""
    pins = []


# fan angles of the fries, top to bottom (gen_vendor.WING_FRIES); their rest rotation is the fan
FAN = [62, 44, 27, 11, -4, -18, -31]
FAN_MID = 14


def form_shown(a):
    for b in ('blood', 'butter', 'fry_crown', 'wing_r', 'wing_l'):
        a.scale(b, [(0, SHOWN)], 'lin')
    return a


def wing(a, side, s, keys, ripple=0.0):
    """keys: [(t, back, up, spread)] for one wing. back/up turn the whole wing (right wing: +Y sweeps
    it back, +Z raises it; mirrored on the left); spread 1 is the fan as built, 0 folds every fry
    onto the middle one, above 1 fans them wider. `ripple` delays the fries down the fan."""
    a.rot('wing_' + side, [(k[0], [0, k[1] * s, k[2] * s]) + tuple(k[4:]) for k in keys])
    for i, ang in enumerate(FAN):
        off = (ang - FAN_MID) * s
        a.rot('fry_%s%d' % (side, i + 1),
              [(round(k[0] + ripple * i, 3), [0, 0, off * (1 - k[3])]) + tuple(k[4:]) for k in keys])


def crown_spin(a, length, turns=1):
    """The crown turns a quarter (its pattern repeats every 90 degrees) per `turns` loops."""
    a.rot('fry_crown', [(0, [0, 0, 0]), (length, [0, 90 * turns, 0])], 'lin')
    a.pos('fry_crown', [(0, [0, 0, 0]), (length / 2, [0, 1.0, 0]), (length, [0, 0, 0])])


def f_sprout():
    """3.5 s (with P2_SCREAM). At the scream (0.75 s) the butter drops onto his head with a plop,
    the wings burst out folded and fan open fry by fry, beat twice, and the crown comes down out
    of the air over his head, turning."""
    a = F('p2_sprout', 3.5, 'hold')
    a.scale('blood', [(0, SHOWN)], 'lin')
    a.scale('butter', [(0, HIDDEN), (0.9, HIDDEN), (1.05, [1.4, 0.5, 1.4], 'easeOutQuad'), (1.3, [0.9, 1.2, 0.9]),
                       (1.5, [1, 1, 1])], 'lin')
    a.pos('butter', [(0, [0, 0, 0]), (0.9, [0, 8, 0]), (1.05, [0, 0, 0], 'easeInQuad'), (3.5, [0, 0, 0])], 'lin')
    for side, s in (('r', 1), ('l', -1)):
        a.scale('wing_' + side, [(0, HIDDEN), (0.95, HIDDEN), (1.15, [1.15, 1.15, 1.15], 'easeOutBack'), (1.35, SHOWN)], 'lin')
        wing(a, side, s, [(0, 70, -10, 0), (1.1, 70, -10, 0), (1.5, 10, 30, 1.25, 'easeOutBack'), (1.9, 20, -20, 0.6),
                          (2.3, 6, 40, 1.3), (2.7, 20, -20, 0.6), (3.1, 6, 40, 1.3), (3.5, 22, 14, 1.0)], ripple=0.03)
    a.scale('fry_crown', [(0, HIDDEN), (1.2, HIDDEN), (1.25, SHOWN)], 'lin')
    a.pos('fry_crown', [(0, [0, 16, 0]), (1.25, [0, 16, 0]), (2.2, [0, 0, 0], 'easeOutBounce'), (3.5, [0, 0, 0])], 'lin')
    a.rot('fry_crown', [(0, [0, 0, 0]), (1.25, [0, 0, 0]), (2.2, [0, 270, 0], 'easeOutQuad'), (3.5, [0, 360, 0])], 'lin')
    a.sound(1.05, 'plop').sound(1.5, 'flap').sound(2.3, 'flap').sound(3.1, 'flap').sound(2.2, 'ding')
    return a


def f_idle():
    """2.4 s loop. Wings half spread, breathing, the fries rippling; the crown turns; the butter
    slumps a little as it melts."""
    a = form_shown(F('p2_form_idle', 2.4, True))
    for side, s in (('r', 1), ('l', -1)):
        wing(a, side, s, [(0, 22, 12, 1.0), (1.2, 26, 22, 1.12), (2.4, 22, 12, 1.0)], ripple=0.06)
    crown_spin(a, 2.4)
    a.scale('butter', [(0, [1, 1, 1]), (1.2, [1.06, 0.9, 1.06]), (2.4, [1, 1, 1])])
    return a


def f_fly():
    """1.2 s loop. Flying: two big beats, fries fanned wide on the downstroke, folded on the way up."""
    a = form_shown(F('p2_form_fly', 1.2, True))
    for side, s in (('r', 1), ('l', -1)):
        wing(a, side, s, [(0, 8, 46, 0.7), (0.3, 18, -24, 1.35), (0.6, 8, 46, 0.7), (0.9, 18, -24, 1.35), (1.2, 8, 46, 0.7)],
             ripple=0.025)
    crown_spin(a, 1.2)
    a.sound(0.25, 'flap').sound(0.85, 'flap')
    return a


def f_attack():
    """0.8 s loop. Wings flared high and wide over him, quivering; the crown spins fast."""
    a = form_shown(F('p2_form_attack', 0.8, True))
    for side, s in (('r', 1), ('l', -1)):
        wing(a, side, s, [(0, 4, 34, 1.3), (0.4, 6, 38, 1.4), (0.8, 4, 34, 1.3)], ripple=0.03)
    crown_spin(a, 0.8)
    return a


def f_aletazo():
    """3.4 s (BossState.ALETAZO: b_aletazo turns him). Folded in small; the right one flung out as long again as he is tall (0.85 s), the left (1.7 s); both back, open as far as they go (2.5 s), and shut
    in front of him (2.65 s)."""
    a = form_shown(F('p2_form_aletazo', 3.4, 'hold'))
    small, long_ = [1, 1, 1], [1.9, 1.5, 1.5]
    for side, s, hit in (('r', 1, .85), ('l', -1, 1.7)):
        k = [(0, 8, 20, 1), (.3, 40, -10, .3), (round(hit - .16, 2), 44, -14, .25), (hit, 0, -6, 1.45, 'easeInCubic'), (round(hit + .2, 2), 4, -4, 1.4)] + ([(1.27, 40, -8, .4), (1.9, 36, -4, .5)] if side == 'r' else [])
        wing(a, side, s, k + [(2.24, 34, 26, 1.4), (2.50, 42, 30, 1.5), (2.65, -84, 4, .9, 'easeInCubic'), (2.95, -78, 4, .9), (3.4, 8, 20, 1)])
        a.scale('wing_' + side, [(0, SHOWN), (hit - .16, small), (hit, long_, 'easeInCubic'), (hit + .2, long_), (hit + .42, small), (2.3, [1.4, 1.4, 1.4]), (2.65, [1.8, 1.4, 1.4], 'easeInCubic'), (2.95, [1.7, 1.3, 1.3]), (3.4, SHOWN)], 'lin')
    crown_spin(a, 3.4, 4)
    return a


def f_lift():
    """1.0 s, held. Wings thrown straight up and fanned to the full (the van over his head, the meteors)."""
    a = form_shown(F('p2_form_lift', 1.0, 'hold'))
    for side, s in (('r', 1), ('l', -1)):
        wing(a, side, s, [(0, 22, 12, 1.0), (0.4, -6, 58, 1.5, 'easeOutBack'), (1.0, -6, 58, 1.5)], ripple=0.03)
    crown_spin(a, 1.0, 2)
    return a


def f_aura():
    """4.0 s, held (the aura farm in P2_APOLOGY). The wings open, slowly, wider and wider, the fries
    fanning out one after another, and stay spread; the crown turns, unhurried."""
    a = form_shown(F('p2_form_aura', 4.0, 'hold'))
    for side, sgn in (('r', 1), ('l', -1)):
        wing(a, side, sgn, [(0, 22, 12, 1.0), (2.5, 4, 40, 1.45, 'easeInOutSine'), (4.0, 2, 44, 1.5)], ripple=0.08)
    a.rot('fry_crown', [(0, [0, 0, 0]), (4.0, [0, 90, 0])], 'lin')
    a.sound(1.2, 'flap')
    return a


# ---- Ascended Papon's eagle wings (the "form" controller; gen_ascended.py's wing_r > wing_r2..4 and _l), after the
# Spiritcaller's (Illage & Spillage): folded down behind him, they open a segment at a time, overshoot, and beat
WING_BONES = ['wing_%s', 'wing_%s2', 'wing_%s3', 'wing_%s4']


def wings_shown(a):
    for side in ('r', 'l'):
        a.scale('wing_' + side, [(0, SHOWN)], 'lin')


def wing_keys(a, keys):
    """keys: [(t, root (x, y, z), segments' fold (y), ease)] for the right wing; the left mirrors it (y, z negated)."""
    for side, sgn in (('r', 1), ('l', -1)):
        a.rot('wing_' + side, [(t, [r[0], r[1] * sgn, r[2] * sgn]) + ((e,) if e else ()) for t, r, f, e in keys], 'lin')
        for i in range(1, 4):
            a.rot(WING_BONES[i] % side, [(t, [0, f[i - 1] * sgn, 0]) + ((e,) if e else ()) for t, r, f, e in keys], 'lin')


FOLDED = ([0, 70, -48], [60, 60, 60])


def f_wings_unfurl():
    """2.0 s: folded down behind his back, the wings swing out (0-0.5), each segment opens after the one before
    (0.35-1.1, overshooting), and one great beat down and up (1.2-2.0)."""
    a = F('a_wings_unfurl', 2.0, 'hold')
    wings_shown(a)
    r0, f0 = FOLDED
    wing_keys(a, [(0, r0, f0, None), (0.5, [0, 8, 14], [60, 60, 60], 'easeOutBack'), (0.7, [0, 4, 10], [-8, 60, 60], 'easeOutBack'),
                  (0.9, [0, 2, 8], [0, -8, 60], 'easeOutBack'), (1.1, [0, 0, 6], [0, 0, -8], 'easeOutBack'),
                  (1.3, [0, 0, 6], [2, 2, 0], None), (1.6, [0, -6, -22], [6, 8, 12], 'easeInQuad'), (2.0, [0, 0, 0], [0, 0, 0], 'easeOutQuad')])
    return a


def f_wings_sprout():
    """1.4 s (from the downbeat): out of his back in a tick or two and thrown open to their full reach before the light has gone, past straight; held there, shuddering;
    and one beat."""
    a = F('a_wings_sprout', 1.4, 'hold')
    for side in ('r', 'l'):
        a.scale('wing_' + side, [(0, [0.05, 0.05, 0.05]), (0.05, [0.7, 0.7, 0.7], 'easeOutQuad'), (0.2, [1.3, 1.3, 1.3], 'easeOutQuad'), (0.5, [1.1, 1.1, 1.1], 'easeInOutSine'), (1.0, [1.08, 1.08, 1.08]), (1.4, [1, 1, 1], 'easeInOutSine')], 'lin')
    r0, f0 = FOLDED
    wing_keys(a, [(0, r0, f0, None), (0.08, [0, 20, 6], [30, 40, 40], 'easeOutQuad'), (0.24, [0, -10, 24], [-8, -10, -12], 'easeOutQuad'), (0.34, [0, -6, 18], [-4, -5, -6], 'easeInOutSine'), (0.44, [0, -9, 22], [-7, -8, -9], 'easeInOutSine'),
                  (0.7, [0, -7, 19], [-5, -6, -8], 'easeInOutSine'), (1.05, [0, -6, -22], [6, 8, 12], 'easeInQuad'), (1.4, [0, 0, 0], [0, 0, 0], 'easeOutQuad')])
    return a


def f_wings_none():
    """1.0 s loop: he has no wings yet (gold already: his tuning, his song)."""
    a = F('a_wings_none', 1.0, True)
    for side in ('r', 'l'):
        a.scale('wing_' + side, [(0, HIDDEN)], 'lin')
    return a


def f_wings_slam():
    """1.0 s: drawn in behind him, and thrown open all at once ("GO!!!"), past straight and back."""
    a = F('a_wings_slam', 1.0, 'hold')
    wings_shown(a)
    wing_keys(a, [(0, [0, 26, -10], [26, 26, 22], None), (.12, [0, -12, 20], [-10, -12, -14], 'easeOutQuad'), (.45, [0, 4, 6], [4, 5, 6], 'easeInOutSine'), (1.0, [0, 0, 0], [0, 0, 0], 'easeInOutSine')])
    return a


def f_wings_idle():
    """3.0 s loop: open, breathing, the tips stirring."""
    a = F('a_wings_idle', 3.0, True)
    wings_shown(a)
    wing_keys(a, [(0, [0, 0, 0], [0, 0, 0], None), (1.5, [0, -3, -5], [2, 3, 4], 'easeInOutSine'), (3.0, [0, 0, 0], [0, 0, 0], 'easeInOutSine')])
    return a


def f_wings_fly():
    """0.8 s loop: the beat, the outer segments lagging behind the root (a whip through the wing)."""
    a = F('a_wings_fly', 0.8, True)
    wings_shown(a)
    wing_keys(a, [(0, [0, 0, 22], [-6, -10, -14], None), (0.4, [0, 6, -30], [8, 12, 16], 'easeInOutSine'), (0.8, [0, 0, 22], [-6, -10, -14], 'easeInOutSine')])
    return a


def f_wings_folded():
    """1.0 s loop: folded down behind his back (phase four: beaten, on the ground)."""
    a = F('a_wings_folded', 1.0, True)
    wings_shown(a)
    r0, f0 = FOLDED
    wing_keys(a, [(0, r0, f0, None), (1.0, r0, f0, None)])
    return a


FORM = [f_sprout, f_idle, f_fly, f_attack, f_aletazo, f_lift, f_aura, f_wings_unfurl, f_wings_sprout, f_wings_none, f_wings_slam, f_wings_idle, f_wings_fly, f_wings_folded]


def b_salsa_burst():
    """1.3 s (BossState.SALSA_BURST, 26 t). Face-tanked: he balls up, arms clamped round himself, shaking and
    swelling red-hot (0-0.45 s), then BURSTS (0.5 s): arms and legs flung out in a star, body stretched tall,
    a hop off the ground; and settles, panting."""
    a = angry(B('salsa_burst', 1.3, 'hold'))
    shake = [(round(0.04 * i, 2), [0.4 if i % 2 else -0.4, -2.5, 0]) for i in range(12)]
    a.pos('root', [(0, [0, 0, 0])] + shake + [(0.5, [0, 3, 0], 'easeOutExpo'), (0.75, [0, 0, 0], 'easeInQuad'), (1.3, [0, 0, 0])], 'lin')
    a.scale('body', [(0, [1, 1, 1]), (0.45, [1.18, 0.82, 1.18], 'easeInQuad'), (0.5, [0.84, 1.32, 0.84], 'easeOutExpo'),
                     (0.7, [1.06, 0.96, 1.06]), (0.9, [1, 1, 1]), (1.3, [1.02, 1.02, 1.02])], 'lin')
    a.rot('torso', [(0, [0, 0, 0]), (0.45, [24, 0, 0], 'easeInQuad'), (0.5, [-26, 0, 0], 'easeOutExpo'), (0.9, [6, 0, 0]),
                    (1.3, [10, 0, 0])], 'lin')
    for arm, sg in (('arm_r', 1), ('arm_l', -1)):
        a.rot(arm, [(0, [-20, 0, 24 * sg]), (0.4, [-70, -60 * sg, 0], 'easeInQuad'), (0.5, [-40, 0, 130 * sg], 'easeOutExpo'),
                    (0.85, [-30, 0, 110 * sg]), (1.3, [10, 0, 30 * sg], 'easeInOutSine')], 'lin')
        stretch(a, arm, [(0, 1), (0.4, 1.2), (0.5, 1.6, 'easeOutExpo'), (0.85, 1.4), (1.3, 1)])
    for leg, sg in (('leg_r', 1), ('leg_l', -1)):
        a.rot(leg, [(0, [0, 0, 0]), (0.45, [-10, 0, 0]), (0.5, [0, 0, 30 * sg], 'easeOutExpo'), (0.8, [0, 0, 6 * sg]),
                    (1.3, [0, 0, 0])], 'lin')
    a.scale('sweat', [(0, HIDDEN), (0.1, SHOWN), (1.3, SHOWN)], 'lin')
    a.sound(0.05, 'nervous').sound(0.5, 'slam').sound(0.55, 'roar')
    return a


def b_arena_fryer():
    """2.0 s (BossState.ARENA_FRYER, 40 t: La Freidora). Down on his haunches, fists back (0.3 s); up with his knees to his chin, and both feet into the sand (0.7 s); the right one again, all his weight
    over it (1.2 s); and his hand goes out over what he has done, palm down, feeling the heat of it."""
    a = angry(B('arena_fryer', 2.0, 'hold'))
    fa.poses(a, [
        (0, None, REST),
        (.26, 'easeOutQuad', dict(hip=[8, 0, 0], at=[0, -4.0, 1.2], torso=[22, 0, 0], body=.78, **two([40, 0, 34], 1.15), leg_r=[-20, 0, 12], leg_l=[-20, 0, -12])),
        (.46, 'easeOutQuad', dict(hip=[-8, 0, 0], at=[0, 8.0, .4], torso=[-16, 0, 0], body=1.18, **two([-168, 0, 34], 1.5), leg_r=[-70, 0, 10], leg_l=[-70, 0, -10])),
        (.56, 'easeInOutSine', dict(at=[0, 8.6, .4], leg_r=[-80, 0, 10], leg_l=[-80, 0, -10])),
        (.70, 'strike', dict(hip=[10, 0, 0], at=[0, -2.8, -.6], torso=[28, 0, 0], body=.72, **two([-10, 0, 78], 1.3), leg_r=[-16, 0, 22], leg_l=[-16, 0, -22])),
        (.82, 'easeOutQuad', dict(at=[0, -1.4, -.4], torso=[18, 0, 0], body=.96)),
        (1.04, 'easeInOutSine', dict(hip=[-6, 0, 14], at=[-1.8, .4, .6], torso=[-10, 0, 10], body=1.10, r=[-150, 0, 40], l=[-20, 0, -80], rr=1.4, lr=1.3, leg_r=[-84, 0, 10], leg_l=[4, 0, -4])),
        (1.20, 'strike', dict(hip=[12, 0, -8], at=[1.4, -2.6, -1.0], torso=[26, 0, -6], body=.76, r=[-4, 0, 70], l=[-12, 0, -76], leg_r=[-20, 0, 14], leg_l=[18, 0, -14])),
        (1.42, 'easeOutBack', dict(hip=[4, 22, 0], at=[0, -1.0, -.8], torso=[14, 30, 0], body=.98, r=[-78, 20, 40], rr=1.6, l=[24, 0, -22], lr=1.0, leg_r=[-14, 0, 9], leg_l=[14, 0, -9])),
        (1.78, 'easeInOutSine', dict(hip=[4, -24, 0], torso=[14, -30, 0], r=[-78, -34, 10], r_at=[1, 0, -4])),
        (2.0, 'easeInOutSine', dict(REST)),
    ], wrist=None)
    a.sound(0.2, 'tell_heavy').sound(0.5, 'jump').sound(0.7, 'slam').sound(1.2, 'slam').sound(1.6, 'chuckle')
    return fought(a, .7, 1.2, both=True, clear='rl', weapon=None)


def b_arena_heckle():
    """1.6 s (BossState.ARENA_HECKLE, 32 t: Abucheo). His back to you, a hand behind his ear to one side of the house and the other (0.25, 0.55 s), more, MORE, with both arms (0.8 s); then he
    comes round and gives them you, arm out straight (1.0 s), and leans back to enjoy it."""
    a = angry(B('arena_heckle', 1.6, 'hold'))
    ear = dict(at=[0, -1.0, 0], body=1.0, leg_r=[-6, 0, 12], leg_l=[8, 0, -12])
    fa.poses(a, [
        (0, None, REST),
        (.24, 'easeOutQuad', dict(ear, hip=[4, 128, 10], torso=[10, 20, 12], r=[-140, 26, 40], rr=1.25, l=[20, 0, -30])),
        (.40, 'easeInOutSine', dict(ear, hip=[6, 134, 13], torso=[14, 24, 14])),
        (.56, 'easeInOutSine', dict(ear, hip=[4, 214, -10], torso=[10, -20, -12], l=[-140, -26, -40], lr=1.25, r=[20, 0, 30], rr=1.0)),
        (.70, 'easeOutBack', dict(ear, hip=[-6, 190, 0], at=[0, 1.6, 0], torso=[-18, 0, 0], body=1.14, **two([-164, 0, 34], 1.5))),
        (.86, 'easeInOutSine', dict(hip=[4, 176, 0], at=[0, -2.0, 0], torso=[8, 0, 0], body=.90, **two([-120, 0, 50], 1.2))),
        (1.00, 'strike', dict(hip=[6, -14, -3], at=[0, -.6, -2.4], torso=[14, -18, -3], body=1.05, r=[-90, -8, 4], rr=1.9, l=[24, 0, -46], lr=1.1, leg_r=[-26, 0, 7], leg_l=[22, 0, -8])),
        (1.30, 'easeInOutSine', dict(hip=[-8, -10, 0], at=[0, .2, 1.4], torso=[-14, -12, 3], body=1.03, r=[-90, -6, 6], rr=1.6, l=[-30, 0, -70])),
        (1.60, 'easeInOutSine', dict(REST)),
    ], wrist=None)
    a.sound(0.7, 'hype').sound(1.0, 'grunt').sound(1.3, 'chuckle')
    return fought(a, 1.0, both=True, clear='rl', weapon=None)


def b_p2_masher():
    """6.5 s (BossState.P2_MASHER, 130 t: El Machacador). Both hands up onto the handle in the sky (0.4 s) and hand over hand, climbing it down (to 1.9 s). Then three times (PaponBossEntity.MASHER_SLAMS:
    2.5, 4.1, 5.6 s): hanging off it right back on his heels, and DOWN, folded over it, his feet leaving him; a grind of it either way; and heaving it back up from the knees. Lets go, shakes his arms out."""
    slams = [2.5, 4.1, 5.6]
    a = angry(B('p2_masher', 6.5, 'hold'))
    hang = dict(hip=[-10, 0, 0], at=[0, 1.2, 1.4], torso=[-20, 0, 0], body=1.12, **two([-186, 0, 8], 1.7), leg_r=[18, 0, 9], leg_l=[6, 0, -9], **HOME)
    down = dict(hip=[18, 0, 0], at=[0, -3.4, -2.6], torso=[38, 0, 0], body=.72, **two([-56, 0, 8], 1.6), leg_r=[34, 0, 14], leg_l=[28, 0, -14])
    rows = [(0, None, REST), (.38, 'easeOutBack', hang)]
    for i in range(5):
        k = 1 if i % 2 == 0 else -1
        rows.append((round(.66 + .27 * i, 2), 'easeInOutSine', dict(hip=[-4, 10 * k, 8 * k], at=[.6 * k, .2, .4], torso=[-12, 12 * k, 9 * k], body=.98, r=[-116, 0, 26] if k > 0 else [-190, 0, 14], rr=1.1 if k > 0 else 1.85,
                                                                l=[-116, 0, -26] if k < 0 else [-190, 0, -14], lr=1.1 if k < 0 else 1.85, leg_r=[24 if k > 0 else 2, 0, 8], leg_l=[2 if k > 0 else 24, 0, -8])))
    for n, sl in enumerate(slams):
        big = 1 + .12 * n
        rows += [(round(sl - .42, 2), 'easeInOutSine', hang), (round(sl - .2, 2), 'easeInOutSine', dict(hang, hip=[-14 * big, 0, 0], at=[0, 2.4, 2.8 * big], torso=[-28 * big, 0, 0], body=1.17)), (sl, 'strike', down),
                 (round(sl + .16, 2), 'easeOutQuad', dict(down, hip=[17, 12, 0], torso=[34, 16, 4], body=.80, leg_r=[6, 0, 14], leg_l=[2, 0, -14])), (round(sl + .32, 2), 'easeInOutSine', dict(down, hip=[17, -12, 0], torso=[34, -16, -4], body=.80, leg_r=[2, 0, 14], leg_l=[6, 0, -14]))]
        if n < 2: rows.append((round(sl + .72, 2), 'easeInOutSine', dict(hip=[6, 0, 5], at=[0, -2.2, .6], torso=[10, 0, 6], body=.88, **two([-150, 0, 12], 1.3), leg_r=[-26, 0, 12], leg_l=[-20, 0, -12])))
        a.sound(round(sl - .45, 2), 'tell_heavy').sound(round(sl - .2, 2), 'roar' if n == 2 else 'grunt').sound(sl, 'slam')
    rows += [(6.12, 'easeOutQuad', dict(hip=[-2, 0, 4], at=[0, -.6, 0], torso=[-4, 0, 6], body=1.02, **two([-16, 0, 62], 1.3), leg_r=[-6, 0, 9], leg_l=[8, 0, -9])), (6.28, 'easeInOutSine', dict(torso=[-2, 0, -6], **two([-6, 0, 38], 1.1))), (6.5, 'easeInOutSine', dict(REST))]
    fa.poses(a, rows, wrist=None)
    a.sound(0.4, 'grunt')
    return fought(a, *slams, both=True, clear='rl', weapon=None)


def b_arena_ola():
    """1.8 s (BossState.ARENA_OLA, 36 t: La Ola). He does it himself: down (0.25 s) and up on his toes, arms thrown up, on one side, across, the other (0.5 to 1.1 s), the whole house after him; then he
    has it, a great armful of it low behind him (1.2 s), and slings it over you (1.4 s)."""
    a = angry(B('arena_ola', 1.8, 'hold'))
    fa.poses(a, [
        (0, None, REST),
        (.22, 'easeOutQuad', dict(hip=[8, 34, 0], at=[1.6, -4.0, 0], torso=[22, 12, 10], body=.80, **two([-20, 0, 26], 1.0), leg_r=[-20, 0, 12], leg_l=[-14, 0, -12])),
        (.48, 'easeOutBack', dict(hip=[-6, 20, 12], at=[1.8, 3.2, 0], torso=[-14, 10, 14], body=1.18, **two([-178, 0, 26], 1.65), leg_r=[14, 0, 8], leg_l=[14, 0, -8])),
        (.78, 'easeInOutSine', dict(hip=[-4, -4, 0], at=[0, 1.8, 0], torso=[-14, 0, 0], body=1.10, **two([-178, 0, 30], 1.5))),
        (1.00, 'easeInOutSine', dict(hip=[-6, -22, -13], at=[-1.8, 3.0, 0], torso=[-12, -12, -15], body=1.16, **two([-176, 0, 26], 1.65))),
        (1.22, 'easeInOutSine', dict(hip=[4, 44, 6], at=[1.4, -3.2, 1.8], torso=[12, 48, 8], body=.86, r=[10, 0, 60], rr=1.4, l=[-70, -36, 14], lr=1.4, l_at=[-1, 0, -5], leg_r=[20, 0, 12], leg_l=[-22, 0, -10])),
        (1.40, 'strike', dict(hip=[4, -22, -5], at=[-.8, .4, -3.0], torso=[8, -30, -6], body=1.10, r=[-118, -14, 10], rr=1.9, l=[-96, 0, -40], lr=1.6, l_at=[0, 0, 0], leg_r=[-32, 0, 7], leg_l=[28, 0, -8])),
        (1.55, 'easeOutQuad', dict(hip=[4, -28, -6], torso=[10, -36, -7], rr=1.5, lr=1.3, body=1.0)),
        (1.80, 'easeInOutSine', dict(REST)),
    ], wrist=None)
    a.sound(0.45, 'hype').sound(1.15, 'tell_heavy').sound(1.36, 'swing')
    return fought(a, 1.4, both=True, clear='rl', weapon=None)


def b_arena_stampede():
    """1.8 s (BossState.ARENA_STAMPEDE, 36 t: Estampida). Two fingers in his mouth, a breath that fills him right up (0.3 s), and the whistle, all of it out of him (0.5 s); then both arms flung wide to the
    gates (0.8 s); he hops down on both feet at the first of them, and beckons (1.3 s)."""
    a = angry(B('arena_stampede', 1.8, 'hold'))
    lips = dict(r=[-128, -44, 0], rr=1.3, r_at=[1, 0, -5], l=[14, 0, -36], lr=1.0)
    fa.poses(a, [
        (0, None, REST),
        (.18, 'easeOutQuad', dict(lips, hip=[-4, 6, 0], at=[0, -.2, .8], torso=[-8, 6, 0], body=1.02)),
        (.36, 'easeInOutSine', dict(lips, hip=[-9, 6, 0], at=[0, .8, 1.8], torso=[-20, 6, 0], body=[1.12, 1.12, 1.12], leg_r=[10, 0, 7], leg_l=[10, 0, -7])),
        (.48, 'strike', dict(lips, hip=[8, 4, 0], at=[0, -1.2, -2.2], torso=[20, 4, 0], body=[.92, .94, .92], leg_r=[-16, 0, 8], leg_l=[16, 0, -8])),
        (.64, 'easeInOutSine', dict(lips, hip=[5, 0, 0], at=[0, -3.0, -.6], torso=[14, 0, 0], body=.84, l=[-60, -30, -6])),
        (.80, 'strike', dict(hip=[-6, 0, 0], at=[0, 3.0, -.4], torso=[-16, 0, 0], body=1.17, **two([-92, 0, 92], 2.0), **HOME, leg_r=[10, 0, 20], leg_l=[10, 0, -20])),
        (1.00, 'easeInQuad', dict(hip=[4, 0, 0], at=[0, -2.4, -.6], torso=[10, 0, 0], body=.80, **two([-86, 0, 96], 1.5), leg_r=[-10, 0, 18], leg_l=[-10, 0, -18])),
        (1.22, 'easeOutBack', dict(hip=[-2, 0, 0], at=[0, -.4, 0], torso=[-6, 0, 0], body=1.03, **two([-92, 0, 78], 1.4))),
        (1.36, 'easeInOutSine', dict(torso=[2, 0, 0], **two([-96, 0, 34], 1.1))),
        (1.50, 'easeInOutSine', dict(torso=[-4, 0, 0], **two([-92, 0, 70], 1.3))),
        (1.80, 'easeInOutSine', dict(REST)),
    ], wrist=None)
    a.sound(0.76, 'hype').sound(1.0, 'slam')
    return fought(a, .8, both=True, clear='rl', weapon=None)


HARDENING = [b_salsa_burst, b_arena_fryer, b_arena_heckle, b_p2_masher, b_arena_ola, b_arena_stampede]


# ===================================================================== phase three: "Para Siempre"

def guitar_poses():
    """His hands on the singer's requinto (p3_guitar, on his right hip, the neck under his mouth), solved on his rig
    like the band's (band_ik): the strumming fist over the soundhole, the fretting hand low and high on the
    neck. client/BossModel keeps the same numbers (STRUM, FRET_LOW, FRET_HIGH) and moves between them."""
    import numpy as np
    import band_ik
    band_ik.GEO = os.path.join(ROOT, 'src/main/resources/assets/papon/geo/entity/papon_boss.geo.json')
    band_ik.RIG = None
    R = band_ik.rig()
    piv = R.pivot('p3_guitar')
    k = GUITAR_SCALE
    xs, _ = band_ik.reach('r', 'hand_r', R.pivot('hand_r'), R.to_world('p3_guitar', piv + k * np.array([0, 0.5, -3.8]), {}),
                          np.array([-50, -40, 0, 2.0]))
    out = {'strum': [round(float(v), 1) for v in xs]}
    x0 = np.array([-60, 30, 0, 2.0])
    # along the neck from the body (4) to the head (12): kept out at his left edge, clear of his mouth
    for name, y in (('low', 8.0), ('mid', 9.5), ('high', 11.2)):
        x, _ = band_ik.reach('l', 'hand_l', R.pivot('hand_l'), R.to_world('p3_guitar', piv + k * np.array([0, y, -3.0]), {}), x0)
        out[name] = [round(float(v), 1) for v in x]
        x0 = x
    return out


def guitar_bent():
    """His arms bent round the requinto (2026-10-06, the user: "his arms loom too long and weird when he plays"): the arms
    hinge at the elbow (papon_ascended's fore_* bones, gen_ascended), the upper arm hanging down beside his belly and the
    forearm coming across the front of the guitar, instead of one stretched stick from the shoulder. Each pose is the arm
    (X, Y, Z), the upper arm's stretch, the forearm (X, Y, Z) and its stretch: the strumming fist over the soundhole, above
    the strings (up), on them (mid) and through them (down), so the strum swings from the elbow; the fretting fist under the
    neck low, mid and high. client/BossModel (BENT_*) blends them in wherever an animation puts his hands on the guitar."""
    import numpy as np
    from scipy.optimize import least_squares
    from pose_solver import rot
    k = GUITAR_SCALE
    gpiv, grot = np.array([-7, 5, -10.4]), rot(0, 0, 86)
    gw = lambda local: gpiv + grot @ (k * np.asarray(local, float))
    upper = 4.0                               # shoulder (y 11) to elbow (y 7)

    def fk(side, x):
        sg = -1 if side == 'r' else 1
        S, E0, F0 = np.array([8 * sg, 11, 0.]), np.array([10.5 * sg, 7, 0.]), np.array([10.5 * sg, 3, 0.])
        Ra, Rf = rot(*x[:3]), rot(*x[4:7])
        off = np.array([0, -(x[3] - 1) * upper, 0])
        fore = lambda q: S + Ra @ (E0 + Rf @ ((np.asarray(q, float) - E0) * [1, x[7], 1]) + off - S)
        return S + Ra @ (E0 + off - S), fore(F0), fore

    def inside(p, m=2.2):
        d = np.minimum(p - (np.array([-8, 4, -8]) - m), (np.array([8, 24, 8]) + m) - p)
        return max(0.0, d.min()) if (d > 0).all() else 0.0

    def solve(side, target, elbow, x0):
        sg = -1 if side == 'r' else 1

        def f(x):
            E, F, fore = fk(side, x)
            along = [fore([10.5 * sg, y, 0]) for y in (6.5, 5, 3.5, 2)] + [E]
            # the fist on its mark, the elbow out by his side, nothing through his belly, the two halves stretched alike
            return np.concatenate([(F - target) * 3, (E - elbow) * 0.25, [inside(p) * 4 for p in along],
                                   [(x[3] - x[7]) * 1.5, x[1] * 0.01, x[5] * 0.01]])
        r = least_squares(f, x0, bounds=([-200, -120, -120, 1, -170, -120, -120, 1], [60, 120, 120, 3, 60, 120, 120, 3]), max_nfev=4000)
        return r.x

    out = {}
    x0 = np.array([-40, -20, 10, 1.8, -60, 0, -20, 1.8])
    for name, dx in (('up', -2.2), ('mid', 0), ('down', 2.2)):
        x0 = solve('r', gw([dx, 0.5, -3.8]), np.array([-13.5, 5.6, -7.8]), x0)
        out['strum_' + name] = [round(float(v), 1) for v in x0]
    x0 = np.array([-30, 20, -10, 1.8, -60, 0, 20, 1.8])
    for name, y in (('low', 8.0), ('mid', 9.5), ('high', 11.2)):
        x0 = solve('l', gw([0, y, -3.0]), np.array([13.0, 4.5, -7.5]), x0)
        out['fret_' + name] = [round(float(v), 1) for v in x0]
    return out


GUITAR = None
GUITAR_SCALE = 1.35
SHOWN_G = [GUITAR_SCALE] * 3     # the requinto as he holds it (both bones), bigger than on the singer


def gp(name):
    global GUITAR
    if GUITAR is None:
        GUITAR = guitar_poses()
    return GUITAR[name]


def guitar_arms(a, t0, t1, ease='easeInOutSine'):
    """Both hands onto the requinto by t0 and held there to t1 (the strum, the fret hand mid-neck)."""
    st, md = gp('strum'), gp('mid')
    return st, md


def b_p3_knockback():
    """BossState.P3_KNOCKBACK (beats knock.*, reworked 2026-10-04: weaker, taking a beating). The hit lands (0): he folds
    round it; flung back through the air (the entity flies him, 0-0.7), down flat on his back (0.7) with a squash, the
    skid (to 1.3); flat out, chest heaving, a hand flopping; an arm pushes him up halfway and gives way (knock.fall), down
    again with a bounce; he rolls onto his side, gets a knee under him (knock.knee), head hanging; "Hhh... that one...
    HURT." (knock.hurt), the back of his hand to his lip; and up (knock.up), swaying, hunched."""
    fall, knee, hurt, up, end = (beat('knock.fall', 54), beat('knock.knee', 76), beat('knock.hurt', 84), beat('knock.up', 130),
                                 beat('knock.end', 150))
    a = B('p3_knockback', end, 'hold')
    a.scale('blood', [(0, SHOWN), (end, SHOWN)], 'lin')
    push = round(fall - 0.55, 2)
    roll = round((fall + knee) / 2, 2)
    heave = [(round(1.4 + 0.42 * i, 2), [-88, 0, 0] if i % 2 else [-86, 0, 0]) for i in range(max(0, int((push - 1.5) / 0.42)))]
    a.rot('root', [(0, [0, 0, 0]), (0.06, [-10, 0, 0], 'easeOutQuad'), (0.65, [-62, 0, 0], 'easeInQuad'), (0.7, [-88, 0, 0]),
                   (0.78, [-84, 0, 0]), (0.9, [-88, 0, 3]), (1.0, [-88, 0, -3]), (1.1, [-88, 0, 2]), (1.3, [-88, 0, 0])] + heave
          + [(push, [-88, 0, 0]), (round(fall - 0.1, 2), [-48, 0, 6], 'easeInOutSine'), (fall, [-88, 0, 0], 'easeInQuad'),
             (round(fall + 0.15, 2), [-82, 0, 0], 'easeOutQuad'), (round(fall + 0.3, 2), [-88, 0, 0], 'easeInQuad'),
             (roll, [-70, 0, -40], 'easeInOutSine'), (knee, [0, 0, -6], 'easeInOutSine'), (up, [0, 0, -4]),
             (round(up + 0.5, 2), [6, 0, 4], 'easeInOutSine'), (round(up + 0.8, 2), [4, 0, -3]), (end, [3, 0, 2])], 'lin')
    a.pos('root', [(0, [0, 0, 0]), (0.6, [0, 1.5, 0]), (0.7, [0, 3.2, 0]), (push, [0, 3.2, 0]), (round(fall - 0.1, 2), [0, 2.4, 0]),
                   (fall, [0, 3.2, 0], 'easeInQuad'), (roll, [0, 1.5, 0]), (knee, [0, -4.2, 0], 'easeInOutSine'), (up, [0, -4.2, 0]),
                   (round(up + 0.5, 2), [0, -0.8, 0], 'easeInOutSine'), (end, [0, -0.6, 0])], 'lin')
    a.rot('torso', [(0, [0, 0, 0]), (0.05, [34, 0, 0], 'easeOutExpo'), (0.6, [24, 0, 0]), (0.7, [-6, 0, 0], 'easeOutQuad'),
                    (push, [0, 0, 0]), (round(fall - 0.1, 2), [18, 0, 0]), (fall, [0, 0, 0]), (knee, [34, 0, 0], 'easeInOutSine'),
                    (hurt, [30, 0, 0]), (round(hurt + 0.8, 2), [20, 0, 0]), (up, [26, 0, 0]), (round(up + 0.5, 2), [20, 0, 0]), (end, [18, 0, 0])], 'lin')
    wipe = round(hurt + 0.6, 2)
    a.rot('arm_r', [(0, [-20, 0, 20]), (0.05, [-80, 20, 30], 'easeOutExpo'), (0.6, [-110, 10, 40]), (0.72, [-150, 0, 80], 'easeOutQuad'),
                    (push, [-150, 0, 76]), (round(push + 0.15, 2), [20, 0, 30], 'easeInOutSine'), (round(fall - 0.1, 2), [30, 0, 24]),
                    (fall, [-150, 0, 80], 'easeOutQuad'), (roll, [-60, 0, 30]), (knee, [-70, -10, 10], 'easeInOutSine'),
                    (hurt, [-60, -10, 10]), (wipe, DRINK_R, 'easeInOutSine'), (round(wipe + 0.3, 2), [-92, -42, 0]),
                    (round(wipe + 0.6, 2), [-50, -10, 14], 'easeInOutSine'), (up, [-50, -10, 14]), (end, [-8, 0, 18], 'easeInOutSine')], 'lin')
    stretch(a, 'arm_r', [(0, 1), (push, 1), (round(push + 0.15, 2), 1.5), (round(fall - 0.1, 2), 1.4), (fall, 1), (knee, 1.3), (hurt, 1.3),
                         (wipe, 1.6), (round(wipe + 0.6, 2), 1.3), (up, 1.3), (end, 1)])
    a.rot('arm_l', [(0, [-20, 0, -20]), (0.05, [-80, -20, -30], 'easeOutExpo'), (0.6, [-110, -10, -40]), (0.72, [-150, 0, -80], 'easeOutQuad'),
                    (roll, [-150, 0, -70]), (knee, [-40, 10, -8], 'easeInOutSine'), (up, [-40, 10, -8]), (end, [-8, 0, -18], 'easeInOutSine')], 'lin')
    stretch(a, 'arm_l', [(0, 1), (roll, 1), (knee, 1.4), (up, 1.4), (end, 1)])
    for leg, sgn in (('leg_r', 1), ('leg_l', -1)):
        a.rot(leg, [(0, [0, 0, 0]), (0.05, [-40, 0, 6 * sgn], 'easeOutExpo'), (0.6, [-50, 0, 10 * sgn]), (0.72, [-20, 0, 16 * sgn]),
                    (roll, [-30, 0, 10 * sgn]), (knee, [-80 if sgn > 0 else 70, 0, 6 * sgn], 'easeInOutSine'),
                    (up, [-80 if sgn > 0 else 70, 0, 6 * sgn]), (round(up + 0.5, 2), [-10, 0, 8 * sgn], 'easeInOutSine'), (end, [-6, 0, 8 * sgn])], 'lin')
    pant = [(round(1.4 + 0.42 * i, 2), [1.05, 0.96, 1.05] if i % 2 else [0.98, 1.03, 0.98]) for i in range(max(1, int((end - 1.5) / 0.42)))]
    a.scale('body', [(0, [1, 1, 1]), (0.05, [1.1, 0.88, 1.1], 'easeOutExpo'), (0.6, [1, 1, 1]), (0.7, [1.24, 0.78, 1.24]),
                     (0.85, [0.96, 1.04, 0.96], 'easeOutQuad'), (1.0, [1, 1, 1])] + pant, 'lin')
    for brow, sgn in (('brow_r', 1), ('brow_l', -1)):
        a.pos(brow, [(0, [0, 0.8, 0]), (knee, [0, 0.6, 0]), (hurt, [0, 0.9, 0]), (end, [0, 0.2, 0])], 'lin')
        a.rot(brow, [(0, [0, 0, -12 * sgn]), (knee, [0, 0, -14 * sgn]), (end, [0, 0, -4 * sgn])], 'lin')
    a.sound(0.0, 'punch').sound(0.05, 'whoosh').sound(0.7, 'slam').sound(0.75, 'grunt').sound(fall, 'thud').sound(knee, 'grunt')
    return a


def b_p3_glare():
    """BossState.P3_GLARE (beats glare.*, reworked 2026-10-04). Dazed on his feet, swaying, while the camera is his eyes
    (to glare.face); then outrage: "This is NOT my style..." with the back of his hand flicked at the band, "...who do you
    think I AM?!" both arms flung wide, chest out; "Let me show you how to REALLY play.": a thumb to his own chest, a finger
    at the singer, held."""
    face, ns, rp, end = beat('glare.face', 148), beat('glare.notstyle', 158), beat('glare.realplay', 230), beat('glare.end', 290)
    a = angry(B('p3_glare', end, 'hold'), face)
    a.scale('blood', [(0, SHOWN), (face, SHOWN), (round(face + 0.15, 2), HIDDEN, 'easeInQuad'), (end, HIDDEN)], 'lin')
    sway = [(round(0.5 * i, 2), [0, 0, 5 if i % 2 else -5]) for i in range(max(1, int(face / 0.5)))]
    a.rot('root', [(0, [0, 0, 0])] + sway + [(face, [0, 0, 0], 'easeInOutSine'), (end, [0, 0, 0])], 'lin')
    a.pos('root', [(0, [0, -0.6, 0]), (face, [0, -0.4, 0]), (round(face + 0.3, 2), [0, 0, 0], 'easeOutQuad'), (end, [0, 0, 0])], 'lin')
    who = round(ns + 1.6, 2)
    a.rot('torso', [(0, [20, 0, 0]), (face, [16, 0, 0]), (round(face + 0.3, 2), [4, 0, 0], 'easeOutQuad'), (ns, [4, 0, 0]),
                    (round(ns + 0.6, 2), [6, -8, 0]), (who, [-18, 0, 0], 'easeOutBack'), (round(who + 0.8, 2), [-14, 0, 0]),
                    (rp, [-4, 0, 0]), (round(rp + 0.6, 2), [-6, 0, 0]), (end, [-4, 0, 0])], 'lin')
    a.scale('body', [(round(0.42 * i, 2), [1.04, 0.97, 1.04] if i % 2 == 0 else [0.99, 1.02, 0.99]) for i in range(max(1, int(face / 0.42)))]
            + [(face, [1, 1, 1]), (who, [1.08, 1.06, 1.08], 'easeOutBack'), (round(who + 0.8, 2), [1.04, 1.03, 1.04]), (end, [1.02, 1.02, 1.02])])
    flick = round(ns + 0.5, 2)
    a.rot('arm_r', [(0, [-6, 0, 18]), (face, [-6, 0, 18]), (round(who - 0.1, 2), [-6, 0, 18]), (who, [-40, 0, 90], 'easeOutBack'),
                    (round(who + 0.8, 2), [-40, 0, 86]), (round(rp + 0.05, 2), [-6, 0, 18], 'easeInOutSine'),
                    (round(rp + 0.35, 2), [-72, -64, 0], 'easeInOutSine'), (round(rp + 0.7, 2), [-72, -64, 0]),
                    (round(rp + 1.1, 2), [-96, -6, 6], 'easeOutBack'), (end, [-96, -6, 6])], 'lin')
    stretch(a, 'arm_r', [(0, 1), (who, 1.5), (round(who + 0.8, 2), 1.5), (round(rp + 0.05, 2), 1), (round(rp + 0.35, 2), 1.15),
                         (round(rp + 0.7, 2), 1.15), (round(rp + 1.1, 2), 1.9), (end, 1.9)])
    a.rot('arm_l', [(0, [-6, 0, -18]), (round(flick - 0.3, 2), [-6, 0, -18]), (round(flick - 0.05, 2), [-70, 40, -10], 'easeInOutSine'),
                    (round(flick + 0.12, 2), [-64, -20, -60], 'easeOutQuad'), (round(who - 0.1, 2), [-50, -10, -40]),
                    (who, [-40, 0, -90], 'easeOutBack'), (round(who + 0.8, 2), [-40, 0, -86]), (round(rp + 0.3, 2), [-6, 0, -18], 'easeInOutSine'),
                    (end, [-6, 0, -18])], 'lin')
    stretch(a, 'arm_l', [(0, 1), (round(flick - 0.3, 2), 1), (round(flick + 0.12, 2), 1.4), (who, 1.5), (round(who + 0.8, 2), 1.5),
                         (round(rp + 0.3, 2), 1)])
    a.sound(flick, 'flick').sound(who, 'roar_small').sound(round(rp + 1.1, 2), 'snap')
    return a


def b_p3_glare_hold():
    """2.0 s loop: hunched, fists, breathing hard (the stalk when he is not moving)."""
    a = angry(B('p3_glare_hold', 2.0, True))
    a.rot('torso', [(0, [10, 0, 0]), (1.0, [12, 0, 0]), (2.0, [10, 0, 0])])
    a.scale('body', [(0, [1.02, 1.02, 1.02]), (1.0, [1, 0.98, 1]), (2.0, [1.02, 1.02, 1.02])])
    a.rot('arm_r', [(0, [-6, 0, 20])], 'lin')
    a.rot('arm_l', [(0, [-6, 0, -20])], 'lin')
    return a


def b_p3_stalk():
    """1.2 s loop. The walk to the band stand: slow, heavy, head down and eyes up, fists, each foot planted (a
    step every 0.6 s: the thuds are the server's)."""
    a = angry(B('p3_stalk', 1.2, True))
    a.rot('leg_r', [(0, [26, 0, 4]), (0.6, [-22, 0, 4], 'easeInOutSine'), (1.2, [26, 0, 4], 'easeInOutSine')])
    a.rot('leg_l', [(0, [-22, 0, -4]), (0.6, [26, 0, -4], 'easeInOutSine'), (1.2, [-22, 0, -4], 'easeInOutSine')])
    a.rot('arm_r', [(0, [-14, 0, 18]), (0.6, [12, 0, 22]), (1.2, [-14, 0, 18])])
    a.rot('arm_l', [(0, [12, 0, -22]), (0.6, [-14, 0, -18]), (1.2, [12, 0, -22])])
    a.rot('torso', [(0, [12, 3, 0]), (0.6, [12, -3, 0]), (1.2, [12, 3, 0])])
    a.pos('root', [(0, [0, 0, 0]), (0.15, [0, -0.6, 0], 'easeOutQuad'), (0.45, [0, 0.4, 0]), (0.6, [0, 0, 0]),
                   (0.75, [0, -0.6, 0], 'easeOutQuad'), (1.05, [0, 0.4, 0]), (1.2, [0, 0, 0])], 'lin')
    a.rot('root', [(0, [0, 0, -3]), (0.6, [0, 0, 3]), (1.2, [0, 0, -3])])
    a.scale('body', [(0, [1.04, 0.96, 1.04]), (0.15, [1.06, 0.94, 1.06]), (0.45, [0.99, 1.02, 0.99]), (0.6, [1.04, 0.96, 1.04]),
                     (0.75, [1.06, 0.94, 1.06]), (1.05, [0.99, 1.02, 0.99]), (1.2, [1.04, 0.96, 1.04])])
    return a


def b_p3_snatch():
    """BossState.P3_SNATCH (beats snatch.*). He looms (drawn up tall, leaning back), a hand out, palm up, with a
    flick of the fingers: "Give me THAT."; on the word (snatch.grab) the hand shoots out to the requinto on the
    singer's belly and rips it away, up over his head by the neck like a trophy; then he swings it down onto
    his own belly, the left hand on the neck (it stays slung there until he plays it)."""
    g, grab, end = beat('snatch.gimme', 6), beat('snatch.grab', 22), beat('snatch.end', 56)
    sw = round(grab + 0.95, 2)              # swung down onto his belly
    a = angry(B('p3_snatch', end, 'hold'))
    md = gp('mid')
    a.scale('p3_guitar_carry', [(0, HIDDEN), (round(grab - 0.01, 2), HIDDEN), (grab, SHOWN_G), (round(sw - 0.01, 2), SHOWN_G), (sw, HIDDEN), (end, HIDDEN)], 'lin')
    a.scale('p3_guitar', [(0, HIDDEN), (round(sw - 0.01, 2), HIDDEN), (sw, SHOWN_G), (end, SHOWN_G)], 'lin')
    a.scale('body', [(0, [1, 1, 1]), (0.3, [0.97, 1.08, 0.97], 'easeOutQuad'), (round(grab - 0.15, 2), [0.97, 1.08, 0.97]),
                     (grab, [1.04, 0.98, 1.04], 'easeOutQuad'), (round(grab + 0.4, 2), [1, 1.02, 1]), (end, [1, 1, 1])], 'lin')
    a.rot('torso', [(0, [6, 0, 0]), (0.3, [-8, 0, 0], 'easeOutQuad'), (round(grab - 0.15, 2), [-8, 0, 0]), (grab, [18, 0, 0], 'easeOutQuad'),
                    (round(grab + 0.3, 2), [-12, -12, 0], 'easeOutBack'), (round(sw - 0.1, 2), [-10, -6, 0]), (sw, [6, 0, 0], 'easeInQuad'),
                    (end, [0, 0, 0])], 'lin')
    a.rot('arm_r', [(0, [-6, 0, 18]), (round(g + 0.1, 2), [-6, 0, 18]), (round(g + 0.35, 2), [-80, -14, 0], 'easeInOutSine'),
                    (round(g + 0.55, 2), [-96, -14, 0], 'easeOutQuad'), (round(g + 0.7, 2), [-80, -14, 0]),
                    (round(grab - 0.15, 2), [-80, -14, 0]), (grab, [-58, -24, 0], 'easeInQuad'),
                    (round(grab + 0.25, 2), [-168, -6, 24], 'easeOutBack'), (round(sw - 0.15, 2), [-160, -6, 28]),
                    (sw, [-40, -10, 18], 'easeInQuad'), (round(sw + 0.4, 2), [-14, 0, 20], 'easeOutQuad'), (end, [-14, 0, 20])], 'lin')
    stretch(a, 'arm_r', [(0, 1), (round(g + 0.1, 2), 1), (round(g + 0.35, 2), 1.4), (round(grab - 0.15, 2), 1.4), (grab, 2.1),
                         (round(grab + 0.25, 2), 1.3), (round(sw - 0.15, 2), 1.3), (sw, 1.2), (round(sw + 0.4, 2), 1)])
    a.rot('arm_l', [(0, [-6, 0, -18]), (round(sw - 0.1, 2), [-6, 0, -18]), (round(sw + 0.3, 2), md[:3], 'easeInOutSine'), (end, md[:3])], 'lin')
    stretch(a, 'arm_l', [(0, 1), (round(sw - 0.1, 2), 1), (round(sw + 0.3, 2), md[3]), (end, md[3])])
    a.sound(round(g + 0.55, 2), 'flick').sound(grab, 'rip').sound(round(grab + 0.05, 2), 'strum').sound(sw, 'cloth').sound(round(sw + 0.1, 2), 'strum')
    return a


def guitar_slung(a, t0=0):
    """The requinto slung on his belly, the left hand on its neck (from t0)."""
    md = gp('mid')
    a.scale('p3_guitar', [(t0, SHOWN_G)], 'lin')
    a.rot('arm_l', [(t0, md[:3])], 'lin')
    stretch(a, 'arm_l', [(t0, md[3])])


IO, OUTQ, INQ, OVER = 'easeInOutSine', 'easeOutQuad', 'easeInQuad', 'easeOutBack'


class Arms:
    """Both his arms through a cutscene clip: a pose is (turn, reach, how far forward the shoulder comes), written for the right one. An arm goes up by Z, out from
    the shoulder (X swings it forward and over, and Z then leans it in through his head); straight always, and never laid out by the hand."""
    REST, HIP, PALM, SKY = ([-10, 0, 20], 1, 0), ([16, 34, 58], 1, 0), ([-14, 0, 138], 1.9, 0), ([-14, 0, 152], 1.9, 0)
    WIDE, WIDER, OPEN, LOW = ([-26, 0, 104], 1.75, 0), ([-30, 0, 114], 1.85, 0), ([-40, 10, 40], 1.1, 0), ([-24, 0, 52], 1.1, 0)
    YOU, FINGER, HEART, FIST = ([-92, 2, 6], 1.9, 5), ([-94, 4, 6], 1.6, 6), ([-78, -50, 0], 1.3, 6), ([-30, 0, 118], 1.4, 0)

    def __init__(self, a):
        self.a, self.k = a, {'arm_r': [], 'arm_l': []}

    @staticmethod
    def m(v):
        """The same with the other arm."""
        return [v[0][0], -v[0][1], -v[0][2]], v[1], v[2]

    def at(self, t, r=None, l=None, ease=IO):
        for n, v in (('arm_r', r), ('arm_l', l)):
            if v is not None:
                self.k[n].append((round(t, 3), v, ease))
        return self

    def both(self, t, v, ease=IO):
        return self.at(t, v, self.m(v), ease)

    def done(self, end):
        for n, ks in self.k.items():
            if not ks:
                continue
            ks.append((end, ks[-1][1], IO))
            self.a.rot(n, [(t, v[0], e) for t, v, e in ks], 'lin')
            self.a.pos(n, [(t, [0, 0, -v[2]], e) for t, v, e in ks], 'lin')
            stretch(self.a, n, [(t, v[1], e) for t, v, e in ks])


# a straight arm on the requinto, its shoulder brought 6 px forward so that it need not be a pole (solved against guitar_poses' marks; client/BossModel NEAR_*)
ON_GUITAR = {'strum': ([-66.5, -21.1, -1.4], 1.72, 6), 'low': ([-68.4, 37.9, 2.0], 1.63, 6), 'mid': ([-67.9, 27.0, 1.6], 1.53, 6), 'high': ([-68.6, 12.6, 0.8], 1.47, 6)}
GUITAR_UP = [0, 2.5, 0]             # hitched up, or his fists are in the sand when he leans over it


# and on his belly, four pixels lower, once he sings: he is off the ground by then, and his mouth is over it (the same marks, 4 px down; client/BossModel LOW_*)
ON_LOW = {'strum': ([-50.4, -20.6, -1.4], 2.04, 6), 'low': ([-51.1, 37.2, 2.0], 1.93, 6), 'mid': ([-49.9, 26.4, 1.6], 1.85, 6), 'high': ([-49.9, 12.2, 0.8], 1.79, 6)}
GUITAR_LOW = [0, -1.5, 0]


def hand_on(which, low=False):
    return (ON_LOW if low else ON_GUITAR)[which]


def slung(a, A, low=False):
    """The requinto on his belly, his left hand on its neck (scene 4)."""
    a.scale('p3_guitar', [(0, SHOWN_G)], 'lin').pos('p3_guitar', [(0, GUITAR_LOW if low else GUITAR_UP)], 'lin')
    A.k['arm_l'].append((0, hand_on('mid', low), IO))


def still_brows(a):
    """His face is client/BossFace's in a cutscene: nothing of the clip's own under it."""
    for brow in ('brow_r', 'brow_l'):
        a.pos(brow, [(0, [0, 0, 0])], 'lin').rot(brow, [(0, [0, 0, 0])], 'lin')


def b_p3_return():
    """BossState.P3_RETURN (beats quiet.*; boss/GodScene walks and turns him). The requinto slung on his belly, his left hand on its neck. Round to the stands; one
    hand up, open; it shuts, and there is not a sound (quiet.still); it comes down when he is ready. Then eight heavy steps, one to a bank of lights."""
    hand, still, walk, end = beat('quiet.hand', 14), beat('quiet.still', 24), beat('quiet.walk', 54), beat('quiet.end', 158)
    a = B('p3_return', end, 'hold')
    A = Arms(a)
    slung(a, A)
    FISTED = ([-14, 0, 132], 1.6, 0)
    A.at(0, A.REST).at(hand - .3, A.REST).at(hand + .2, A.PALM).at(still - .08, A.PALM).at(still + .06, FISTED, None, INQ).at(walk - .55, FISTED).at(walk, A.REST)
    legs, torso, low = {1: [(0, [0, 0, 4]), (walk, [0, 0, 4])], -1: [(0, [0, 0, -4]), (walk, [0, 0, -4])]}, [(0, [0, 0, 0]), (hand, [-4, 0, 0], IO), (still, [-7, 0, 0], IO), (walk - .3, [-6, 0, 0])], [(0, [0, 0, 0]), (walk, [0, 0, 0])]
    for i in range(8):
        # the leg goes out through the step and is under him, his weight on it, when the light goes
        t, side = walk + .6 * i, 1 if i % 2 == 0 else -1
        for g in (1, -1):
            legs[g] += [(round(t + .34, 2), [-26 if g == side else 17, 0, 4 * g], IO), (round(t + .58, 2), [-20 if g == side else 19, 0, 4 * g], INQ)]
        torso += [(round(t + .3, 2), [-5, 0, -2.5 * side], IO), (round(t + .6, 2), [-2, 3 * side, 3 * side], INQ)]
        low += [(round(t + .3, 2), [0, .9, 0], IO), (round(t + .6, 2), [0, -.5, 0], INQ)]
        A.at(t + .6, ([-10 + 14 * side, 0, 20], 1, 0))
    for g, n in ((1, 'leg_r'), (-1, 'leg_l')):
        a.rot(n, legs[g] + [(round(end - .02, 2), [0, 0, 4 * g], IO), (end, [0, 0, 4 * g])], 'lin')
    a.rot('torso', torso + [(end, [2, 0, 0], IO)], 'lin')
    a.pos('root', low + [(end, [0, 0, 0], IO)], 'lin')
    A.done(end)
    still_brows(a)
    return a


def b_p3_blackout():
    """BossState.P3_BLACKOUT (beats gold.*). His head down over the requinto, in the dark; the light finds him and he does not look up. His hand comes onto the
    strings (gold.hand), and stays there: a breath."""
    hand, end = beat('gold.hand', 98), beat('gold.end', 118)
    a = B('p3_blackout', end, 'hold')
    A, st = Arms(a), hand_on('strum')
    slung(a, A)
    A.at(0, A.REST).at(hand - .9, A.REST).at(hand - .1, ([st[0][0] - 14, st[0][1], st[0][2]], st[1], 6)).at(hand + .25, st, None, IO).done(end)
    a.rot('torso', [(0, [2, 0, 0]), (.8, [8, 0, 0], IO), (2.1, [6, 0, .6], IO), (3.4, [8.5, 0, 0], IO), (hand, [7, 0, 0], IO), (end, [5, 0, 0], IO)], 'lin')
    a.scale('body', [(0, [1, 1, 1]), (.8, [.99, 1.01, .99], IO), (2.1, [1.02, 1.02, 1.02], IO), (3.4, [.99, 1, .99], IO), (hand, [1.02, 1.02, 1.02], IO), (end, [1.03, 1.03, 1.03], IO)], 'lin')
    still_brows(a)
    return a


def b_p3_serenade():
    """BossState.P3_SERENADE (beats serenade.*): he plays, and it is what turns him. The hands are client/BossModel's (the record's strums, chord shapes along the
    neck) up to the breath before the downbeat; this is the rest of him: his weight goes into every big strum (hit1 ..) and rides out of it, side to side with the
    6/8 between them; his head comes up with his voice (sing), and he is off the ground, his legs hanging; back on the long notes; over the strings for the pickup,
    everything he has going into it (pick); his hand to the sky (last - .7); down through the strings, and his arms fly open with the wings (last)."""
    end, sing, pick, last = beat('serenade.end', 457), beat('serenade.sing', 236), beat('serenade.pick', 371), beat('serenade.last', 413)
    hits = [beat('serenade.hit%d' % i, 10) for i in range(1, 9)]
    a = B('p3_serenade', end, 'hold')
    a.scale('p3_guitar', [(0, SHOWN_G), (end, SHOWN_G)], 'lin').pos('p3_guitar', [(0, GUITAR_UP), (sing, GUITAR_UP), (round(sing + .8, 2), GUITAR_LOW, IO), (end, GUITAR_LOW)], 'lin')
    A, st = Arms(a), hand_on('strum', True)
    A.at(0, hand_on('strum'), hand_on('mid')).at(sing, hand_on('strum'), hand_on('mid')).at(sing + .8, st, hand_on('mid', True)).at(last - .85, st).at(last - .42, ([-14, 0, 146], 1.9, 0), None, OUTQ).at(last - .12, ([-10, 0, 152], 1.95, 0)).at(last, ([st[0][0] + 6, st[0][1], st[0][2]], st[1], 6), hand_on('mid', True), INQ)
    A.at(last + .16, ([-30, 0, 118], 1.9, 0), A.m(([-30, 0, 118], 1.9, 0)), OVER).at(end, ([-28, 0, 108], 1.85, 0), A.m(([-28, 0, 108], 1.85, 0))).done(end)
    torso, k, i, half = [(0, [5, 0, 0])], .2, 0, .87                     # (a bar of the 6/8, one way and the other)
    while k < last - 1.0:
        lean = -9 if sing + .5 < k < pick - .3 else 5 if k < sing else 9
        big = min((h for h in hits if abs(h - k) < .3), default=None)
        torso.append((round(k, 2), [lean + (7 if big is not None else 0), 0, (5 if i % 2 else -5) * (1.2 if big is not None else 1)], IO))
        k, i = k + half, i + 1
    torso += [(round(last - .4, 2), [-13, 0, 0], IO), (round(last - .1, 2), [-15, 0, 0]), (last, [11, 0, 0], INQ), (round(last + .17, 2), [-20, 0, 0], OVER), (end, [-16, 0, 0], IO)]
    a.rot('torso', torso, 'lin')
    for n, g in (('leg_r', 1), ('leg_l', -1)):
        a.rot(n, [(0, [0, 0, 5 * g]), (sing, [0, 0, 5 * g])] + [(round(sing + 1 + 1.6 * j, 2), [13 + 6 * g * (1 if j % 2 else -1), 0, 5 * g], IO) for j in range(int((last - 1.4 - sing) / 1.6))]
              + [(round(last - .3, 2), [-24, 0, 6 * g], IO), (round(last + .15, 2), [20, 0, 9 * g], OUTQ), (end, [14, 0, 7 * g], IO)], 'lin')
    a.scale('body', [(0, [1.02, .98, 1.02]), (sing, [1, 1, 1], IO), (round(sing + 1.2, 2), [1.04, 1.04, 1.04], IO), (pick, [1.02, 1.02, 1.02], IO), (round(last - .15, 2), [1.10, .92, 1.10], IO), (round(last + .15, 2), [1.02, 1.14, 1.02], OUTQ), (end, [1.06, 1.06, 1.06], IO)], 'lin')
    still_brows(a)
    return a


def b_p3_verdict():
    """BossState.P3_VERDICT (beats verdict.*). "THIS...": his hand flat on the requinto; "...is more my style."; "Learn, muchachos.": one finger up over his shoulder for
    the thirteen behind him, and he does not turn round."""
    ln, end = beat('verdict.line', 8), beat('verdict.end', 91)
    say = max(1.5, end - ln - .3)
    q = lambda f: ln + say * f
    a = B('p3_verdict', end, 'hold')
    A, st = Arms(a), hand_on('strum', True)
    slung(a, A, True)
    PAT, UP = ([st[0][0] - 9, st[0][1], st[0][2]], st[1], 6), ([-6, 0, 128], 1.6, 0)
    A.at(0, A.REST).at(ln - .15, PAT).at(ln + .22, st, None, INQ).at(q(.55), st).at(q(.7), UP).at(q(.78), ([-6, 0, 118], 1.6, 0)).at(q(.86), ([-6, 0, 134], 1.6, 0)).at(q(.94), UP).at(end, UP)
    A.done(end)
    a.rot('torso', [(0, [-8, 0, 0]), (ln + .25, [-3, 0, 0], IO), (q(.5), [-9, 0, 3], IO), (q(.7), [-8, -13, -3], IO), (end, [-9, -13, -3])], 'lin')
    a.scale('body', [(0, [1.03, 1.03, 1.03]), (end, [1.03, 1.03, 1.03])], 'lin')
    still_brows(a)
    return a


@clean()
def b_p3_toss():
    """BossState.P3_TOSS (beats toss.*). The requinto off his belly by the neck, one swing, and over his shoulder without a look (toss.throw). His hands go to his hips.
    The singer has it (toss.catch); he knew he would."""
    thr, end = beat('toss.throw', 20), beat('toss.end', 66)
    a = B('p3_toss', end, 'hold')
    swap = .3
    a.scale('p3_guitar', [(0, SHOWN_G), (swap - .01, SHOWN_G), (swap, HIDDEN), (end, HIDDEN)], 'lin').pos('p3_guitar', [(0, GUITAR_LOW)], 'lin')
    a.scale('p3_guitar_carry', [(0, HIDDEN), (swap - .01, HIDDEN), (swap, SHOWN_G), (thr - .01, SHOWN_G), (thr, HIDDEN), (end, HIDDEN)], 'lin')
    A = Arms(a)
    A.at(0, ([-6, 0, 128], 1.6, 0), hand_on('mid', True)).at(swap, ([-62, -16, 14], 1.4, 0), hand_on('mid', True)).at(thr - .28, ([14, 0, 46], 1.3, 0), A.m(A.REST)).at(thr + .04, ([-34, 0, 142], 1.7, 0), None, OUTQ)
    A.at(thr + .5, ([-20, 0, 146], 1.6, 0)).at(thr + 1.0, A.HIP, A.m(A.HIP)).done(end)
    a.rot('torso', [(0, [-9, -13, -3]), (swap, [2, 4, 0], IO), (thr - .25, [6, 9, 5], IO), (thr + .06, [-12, -6, -5], OUTQ), (thr + .7, [-8, 0, 0], IO), (end, [-11, 0, 3], IO)], 'lin')
    a.scale('body', [(0, [1.03, 1.03, 1.03]), (end, [1.03, 1.03, 1.03])], 'lin')
    still_brows(a)
    return a


def b_p3_to_car():
    """BossState.P3_TO_CAR (beats car.*). Two fingers in his mouth (car.whistle); his hand back on his hip, and he waits for it. In it comes. He watches it stop, rock, and
    lose its bumper (car.bumper); a look down at that; a look at you (car.look: the entity turns him)."""
    w, stop, bump, look, end = (beat('car.' + k, d) for k, d in (('whistle', 14), ('stop', 120), ('bumper', 134), ('look', 146), ('end', 168)))
    a = B('p3_to_car', end, 'hold')
    A = Arms(a)
    LIPS = ([-116, -46, 10], 1.45, 5)
    A.at(0, A.HIP, A.m(A.HIP)).at(w - .5, A.HIP).at(w - .28, ([-70, -20, 40], 1.2, 2)).at(w - .05, LIPS).at(w + .62, LIPS).at(w + 1.15, A.HIP).done(end)
    a.rot('torso', [(0, [-11, 0, 3]), (w - .1, [4, 0, 0], IO), (w + .5, [-7, 0, 0], IO), (w + 1.2, [-8, 0, -3], IO), (stop - 1.2, [-8, 0, 3], IO), (stop + .2, [-6, 0, 0], IO), (bump + .05, [-6, 0, 0]),
                    (bump + .4, [13, 0, 0], IO), (look - .05, [13, 0, 0]), (look + .5, [-7, 0, 4], IO), (end, [-7, 0, 4])], 'lin')
    a.scale('body', [(0, [1.03, 1.03, 1.03]), (end, [1.03, 1.03, 1.03])], 'lin')
    still_brows(a)
    return a


@clean()
def b_p3_crush():
    """BossState.P3_CRUSH (beats crush.*; the car itself: boss/GodScene). Two pats on its hood, like a dog that has been good; "You know what? It's about time I gave this
    thing an upgrade."; his hand goes under it and it is over his head (crush.lifted), the other never leaves his hip: "Out with the OLD..."; his fist shuts, a drum to
    a fold; a ball in his palm (crush.palm), tossed once; his fingers shut on it, and shake with what is in there (crush.fist); straight up (crush.flick), and his hand
    stays up there while the sky does as it is told; and he brings it down (crush.drop)."""
    up, lift, lifted, palm, fist, flick, drop, end = (beat('crush.' + k, d) for k, d in (('upgrade', 4), ('lift', 69), ('lifted', 87), ('palm', 174), ('fist', 192), ('flick', 218), ('drop', 312), ('end', 323)))
    folds = [beat('crush.fold%d' % i, 110 + 10 * i) for i in range(1, 6)]
    a = B('p3_crush', end, 'hold')
    A = Arms(a)
    OVER_IT, ON_IT, UNDER, HELD = ([-92, 0, 12], 1.75, 5), ([-78, 0, 12], 1.8, 5), ([-52, 0, 22], 1.8, 3), ([-14, 0, 150], 1.9, 0)
    A.at(0, A.HIP, A.m(A.HIP)).at(up + .2, OVER_IT).at(up + .55, ON_IT, None, INQ).at(up + .85, OVER_IT).at(up + 1.05, OVER_IT).at(up + 1.35, ON_IT, None, INQ).at(lift - .7, ON_IT)
    A.at(lift - .1, UNDER).at(lift + .35, ([-40, 0, 80], 1.8, 0)).at(lifted, HELD, None, OVER)
    for f in folds:
        A.at(f - .04, HELD).at(f + .07, ([-14, 0, 143], 1.68, 0), None, OUTQ).at(f + .3, HELD)
    HOLD, TOSSED, UP = ([-88, -6, 14], 1.5, 4), ([-94, -6, 14], 1.55, 4), ([-12, 0, 150], 1.95, 0)
    A.at(palm - .4, HELD).at(palm, HOLD).at(palm + .28, HOLD).at(palm + .36, TOSSED, None, OUTQ).at(palm + .7, TOSSED).at(palm + .84, HOLD, None, INQ)
    k, n = fist, 0
    while k < flick - .4:
        A.at(k, ([-88 + (1.6 if n % 2 else -1.6), -6, 14 + (1.5 if n % 4 < 2 else -1.5)], 1.5, 4), None, None)
        k, n = k + .06, n + 1
    A.at(flick - .2, ([-52, 0, 20], 1.4, 3)).at(flick + .08, UP, None, OUTQ).at(flick + .6, ([-16, 0, 146], 1.85, 0)).at(drop - .25, UP).at(drop + .22, ([-30, 0, 34], 1.3, 0), None, INQ).at(end, A.HIP).done(end)
    torso = [(0, [-7, 0, 4]), (up + .2, [2, 0, 0], IO), (up + .55, [7, 0, 0], INQ), (up + .9, [3, 0, 0], IO), (up + 1.35, [7, 0, 0], INQ), (lift - .7, [2, 0, 0], IO), (lift - .1, [13, 0, 5], IO), (lifted, [-7, 0, -5], OVER)]
    for f in folds:
        torso += [(round(f - .04, 3), [-7, 0, -5]), (round(f + .07, 3), [-3, 0, -2.5], OUTQ), (round(f + .3, 3), [-7, 0, -5], IO)]
    a.rot('torso', torso + [(palm, [9, 0, 0], IO), (palm + .7, [8, 0, 0]), (fist, [7, 0, 0], IO), (flick - .2, [14, 0, 3], IO), (flick + .08, [-17, 0, -4], OUTQ), (drop - .25, [-15, 0, -4], IO), (drop + .22, [8, 0, 2], INQ), (end, [-10, 0, 4], IO)], 'lin')
    low = [(0, [0, 0, 0]), (lift - .1, [0, -.8, 0], IO), (lifted, [0, 0, 0], OVER), (flick - .2, [0, -.9, 0], IO), (flick + .08, [0, .5, 0], OUTQ), (flick + .4, [0, 0, 0], IO)]
    a.pos('root', low + [(end, [0, 0, 0])], 'lin')
    for n, g in (('leg_r', 1), ('leg_l', -1)):
        a.rot(n, [(0, [0, 0, 4 * g]), (lift - .1, [0, 0, 11 * g], IO), (palm - .3, [0, 0, 11 * g]), (palm, [0, 0, 5 * g], IO), (end, [0, 0, 5 * g])], 'lin')
    a.scale('body', [(0, [1.03, 1.03, 1.03]), (end, [1.03, 1.03, 1.03])], 'lin')
    still_brows(a)
    return a


def b_p3_showcar():
    """BossState.P3_SHOWCAR (beats showcar.*). It goes round him sideways and he does not follow it: hands on his hips, his eyes shut. His hand opens at his side, and it stops
    under it (showcar.stop). "...and in with the NEW."; the purple (showcar.glow); a smudge. That will not do (showcar.smudge)."""
    stop, line, glow, sm, end = (beat('showcar.' + k, d) for k, d in (('stop', 86), ('line', 94), ('glow', 126), ('smudge', 150), ('end', 184)))
    a = B('p3_showcar', end, 'hold')
    A = Arms(a)
    OUT_, HAND = ([-34, 0, 74], 1.7, 2), ([-52, 0, 50], 1.8, 3)
    A.at(0, A.HIP, A.m(A.HIP)).at(stop - .75, A.HIP).at(stop - .2, OUT_).at(stop + .2, HAND).at(sm + .3, HAND)
    for i in range(3):
        A.at(sm + .4 + .21 * i, ([-60 if i % 2 == 0 else -45, 0, 50], 1.8, 3))
    A.at(glow - .1, None, A.m(A.HIP)).at(glow + .3, None, A.m(([-26, 0, 104], 1.8, 0)), OVER).at(sm - .7, None, A.m(([-26, 0, 98], 1.8, 0))).at(sm - .1, None, A.m(A.HIP))
    A.at(sm + 1.15, HAND).at(sm + 1.35, HAND).at(end, ([-40, 0, 46], 1.5, 2)).done(end)
    a.rot('torso', [(0, [-10, 0, 4]), (.15, [-6, 0, 3], OUTQ), (.8, [-11, 0, 3], IO), (stop - .8, [-11, 0, -3], IO), (stop, [-8, 0, -2], IO), (line + .4, [-8, -10, -2], IO), (glow - .05, [-6, -10, -2]), (glow + .3, [-15, 2, 0], OVER), (sm - .6, [-13, 2, 0], IO), (sm, [-6, -14, 0], IO), (sm + .35, [9, -20, 2], IO),
                    (sm + 1.1, [9, -20, 2]), (sm + 1.5, [-7, -6, 0], IO), (end, [-7, 0, 0], IO)], 'lin')
    a.scale('body', [(0, [1.03, 1.03, 1.03]), (end, [1.03, 1.03, 1.03])], 'lin')
    still_brows(a)
    return a


def b_p3_go():
    """BossState.P3_GO (beats go.*). Round on the thirteen of them, all of him, in a stride (go.turn: the entity turns), and his hands come up, open: "What are you WAITING
    for?!" A look along the line of them, and nobody moves. "GO!!!" (go.go): one arm out at the singer, his wings thrown open."""
    tn, wd, go, end = beat('go.turn', 4), beat('go.line', 34) + .7, beat('go.go', 85), beat('go.end', 119)          # (wd: he opens his mouth)
    a = B('p3_go', end, 'hold')
    A = Arms(a)
    ASK = ([-44, 4, 46], 1.25, 2)
    A.at(0, ([-40, 0, 46], 1.5, 2), A.m(A.HIP)).at(tn + .3, A.LOW, A.m(A.LOW), OUTQ).at(tn + .75, A.REST, A.m(A.REST)).at(wd - .05, A.REST, A.m(A.REST)).at(wd + .25, ASK, A.m(ASK), OVER).at(go - .5, ASK, A.m(ASK)).at(go - .14, ([10, 0, 34], 1.1, 0), A.m(([10, 0, 30], 1, 0))).at(go + .06, A.YOU, A.m(([18, 0, 44], 1.1, 0)), OUTQ)
    A.at(go + .2, ([-88, 2, 6], 1.85, 5)).at(end, ([-90, 2, 6], 1.85, 5)).done(end)
    a.rot('torso', [(0, [-7, 0, 0]), (tn + .25, [6, 0, 5], OUTQ), (tn + .7, [-5, 0, 0], IO), (wd - .1, [-7, 0, 0], IO), (wd + .25, [8, 0, 0], IO), (go - .8, [8, 6, 2], IO), (go - .14, [-9, 0, 0], IO), (go + .06, [16, 0, 0], OUTQ), (go + .3, [12, 0, 0], IO), (end, [10, 0, 0])], 'lin')
    a.scale('body', [(0, [1.03, 1.03, 1.03]), (go - .14, [1.0, 1.05, 1.0], IO), (go + .06, [1.10, 1.05, 1.10], OUTQ), (go + .4, [1.04, 1.03, 1.04], IO), (end, [1.03, 1.03, 1.03])], 'lin')
    for n, g in (('leg_r', 1), ('leg_l', -1)):
        a.rot(n, [(0, [0, 0, 4 * g]), (tn + .2, [16 * g, 0, 8 * g], IO), (tn + .5, [0, 0, 6 * g], IO), (go - .1, [0, 0, 6 * g]), (go + .08, [-14 if g > 0 else 12, 0, 9 * g], OUTQ), (end, [-14 if g > 0 else 12, 0, 9 * g])], 'lin')
    still_brows(a)
    return a


def b_p3_dance():
    """BossState.P3_DANCE (beats dance.*). Turned to you while the singer sings the pickup, head on one side,
    listening; the band crashes in (dance.drop) and it goes through him: chest out, arms back, head back, the fire
    roaring up round the bowl; he rolls his shoulders, cracks his neck one way and the other; and at the very
    end, very quietly, "Now... let's DANCE." (dance.line): down into his stance, the left hand behind his back,
    the right held out to you, palm up, two fingers curling: come here."""
    drop, ln, end = beat('dance.drop', 42), beat('dance.line', 86), beat('dance.end', 150)
    a = B('p3_dance', end, 'hold')
    d1, d2 = round(drop + 0.3, 2), round(drop + 0.9, 2)
    c1, c2 = round(d2 + 0.35, 2), round(d2 + 0.7, 2)
    a.rot('torso', [(0, [0, 0, 8]), (round(drop - 0.1, 2), [0, 0, 8]), (d1, [-26, 0, 0], 'easeOutBack'), (d2, [-6, 0, 0], 'easeInOutSine'),
                    (round(c1 - 0.05, 2), [-4, 0, 0]), (c1, [-4, 0, 14], 'easeOutQuad'), (round(c1 + 0.15, 2), [-4, 0, 0]),
                    (c2, [-4, 0, -14], 'easeOutQuad'), (round(c2 + 0.15, 2), [-2, 0, 0]), (ln, [2, 0, 0]), (round(ln + 0.6, 2), [12, 0, 0], 'easeInOutSine'),
                    (end, [12, 0, 0])], 'lin')
    a.rot('arm_r', [(0, [-6, 0, 16]), (round(drop - 0.1, 2), [-6, 0, 16]), (d1, [30, 0, 50], 'easeOutBack'), (d2, [-10, 0, 22], 'easeInOutSine'),
                    (ln, [-10, 0, 22]), (round(ln + 0.6, 2), [-84, -12, 4], 'easeInOutSine')]
          + [(round(ln + 1.0 + 0.25 * i, 2), [-84 if i % 2 == 0 else -100, -12, 4]) for i in range(5)]
          + [(end, [-84, -12, 4])], 'lin')
    stretch(a, 'arm_r', [(0, 1), (ln, 1), (round(ln + 0.6, 2), 1.6), (end, 1.6)])
    a.rot('arm_l', [(0, [-6, 0, -16]), (round(drop - 0.1, 2), [-6, 0, -16]), (d1, [30, 0, -50], 'easeOutBack'), (d2, [-10, 0, -22], 'easeInOutSine'),
                    (ln, [-10, 0, -22]), (round(ln + 0.6, 2), [30, 30, -10], 'easeInOutSine'), (end, [30, 30, -10])], 'lin')
    a.pos('root', [(0, [0, 0, 0]), (ln, [0, 0, 0]), (round(ln + 0.6, 2), [0, -1.4, 0], 'easeInOutSine'), (end, [0, -1.4, 0])], 'lin')
    for leg, sgn in (('leg_r', 1), ('leg_l', -1)):
        a.rot(leg, [(0, [0, 0, 4 * sgn]), (ln, [0, 0, 4 * sgn]), (round(ln + 0.6, 2), [-14 if sgn > 0 else 10, 0, 12 * sgn], 'easeInOutSine'),
                    (end, [-14 if sgn > 0 else 10, 0, 12 * sgn])], 'lin')
    a.scale('body', [(0, [1, 1, 1]), (round(drop - 0.1, 2), [1, 1, 1]), (d1, [1.12, 1.1, 1.12], 'easeOutBack'), (d2, [1.03, 1.03, 1.03]),
                     (end, [1.03, 1.03, 1.03])], 'lin')
    angry(a, ln)
    a.sound(d1, 'roar_small').sound(c1, 'crack').sound(c2, 'crack').sound(round(ln + 0.6, 2), 'grunt')
    return a


def b_p3_ascend():
    """BossState.P3_ASCEND (beats ascend.*). Up there with his wings beating and his arms open, singing it at them, rocking with it; one arm up as we go round him
    (round), and his fist shuts, and there is nothing (fist); down onto the sand, his knees in it (down). "No more games, amigo.": one finger, no. "Behold...": his arms
    open; "...the POTATO GOD.": wide, his chest out, and everything goes up again (word)."""
    rnd_, fist, down, god, word, end = (beat('ascend.' + k, d) for k, d in (('round', 80), ('fist', 138), ('down', 147), ('god', 159), ('word', 209), ('end', 264)))
    a = B('p3_ascend', end, 'hold')
    A = Arms(a)
    slung(a, A, True)
    W = lambda z, r=1.85: ([-28, 0, z], r, 0)
    NO = lambda z: ([-88, 0, z], 1.5, 6)
    A.at(0, W(108), A.m(W(108)))
    n = int((rnd_ - .2) / .58)
    for i in range(1, n):
        A.at(round(i * .58, 2), W(118 if i % 2 else 102), A.m(W(102 if i % 2 else 118)))
    A.at(rnd_ + .3, ([-14, 0, 146], 1.9, 0), A.m(W(96))).at(rnd_ + 1.4, ([-20, 0, 138], 1.9, 0), A.m(W(112))).at(fist - .25, ([-14, 0, 150], 1.95, 0), A.m(W(100))).at(fist, ([-16, 0, 146], 1.55, 0), A.m(A.LOW), OUTQ)
    A.at(down - .1, ([-16, 0, 140], 1.55, 0), A.m(A.LOW)).at(down + .06, A.LOW, A.m(A.LOW), INQ).at(god - .1, A.REST, A.m(A.REST)).at(god + .4, NO(10)).at(god + .62, NO(-2)).at(god + .84, NO(20)).at(god + 1.06, NO(8)).at(god + 1.4, NO(8))
    A.at(god + 1.95, A.LOW, A.m(A.LOW)).at(word - .1, A.LOW, A.m(A.LOW)).at(word + .12, W(122, 1.95), A.m(W(122, 1.95)), OVER).at(end - .7, W(114), A.m(W(114))).at(end, A.REST, A.m(A.REST)).done(end)
    a.rot('torso', [(0, [-16, 0, 0])] + [(round(i * .58, 2), [-13, 0, 6 if i % 2 else -6], IO) for i in range(1, n)] + [(rnd_ + .4, [-18, 0, -3], IO), (rnd_ + 1.6, [-14, 0, 4], IO), (fist - .2, [-19, 0, 0], IO), (fist + .05, [-4, 0, 0], OUTQ), (down, [4, 0, 0], IO),
                    (down + .1, [21, 0, 0], OUTQ), (god - .1, [0, 0, 2], IO), (god + .4, [1, 0, 0], IO), (god + 1.4, [-2, 0, 0], IO), (word - .15, [5, 0, 0], IO), (word + .12, [-19, 0, 0], OVER), (end - .7, [-16, 0, 0], IO), (end, [-8, 0, 0], IO)], 'lin')
    a.scale('body', [(0, [1.05, 1.05, 1.05]), (down - .05, [1.03, 1.05, 1.03], IO), (down + .08, [1.13, .86, 1.13], OUTQ), (down + .4, [1.03, 1.03, 1.03], IO), (word - .1, [1.06, .97, 1.06], IO), (word + .12, [1.06, 1.14, 1.06], OUTQ), (end - .7, [1.07, 1.07, 1.07], IO), (end, [1.03, 1.03, 1.03], IO)], 'lin')
    a.pos('root', [(0, [0, 0, 0]), (down, [0, 0, 0]), (down + .08, [0, -1.6, 0], OUTQ), (god - .1, [0, 0, 0], IO), (end, [0, 0, 0])], 'lin')
    for nm, g in (('leg_r', 1), ('leg_l', -1)):
        a.rot(nm, [(0, [14, 0, 7 * g])] + [(round(i * .8, 2), [12 + 6 * g * (1 if i % 2 else -1), 0, 6 * g], IO) for i in range(1, int(fist / .8))] + [(down - .1, [4, 0, 8 * g], IO), (down + .08, [-20 if g > 0 else 16, 0, 9 * g], OUTQ), (god - .1, [0, 0, 5 * g], IO), (end, [0, 0, 5 * g])], 'lin')
    still_brows(a)
    return a


def b_winded():
    """2.5 s (BossState.WINDED). Winded after a big move: down onto the sand, hands on his knees, his back heaving, head
    hung and coming up to look at you; the window to hit him."""
    a = B('winded', 2.5, 'hold')
    a.pos('root', [(0, [0, 0, 0]), (0.25, [0, -1.6, 0], 'easeOutQuad'), (2.5, [0, -1.4, 0])], 'lin')
    a.rot('torso', [(0, [0, 0, 0]), (0.3, [36, 0, 0], 'easeOutQuad')] + [(round(0.5 + 0.4 * i, 2), [36 if i % 2 else 30, 0, 0]) for i in range(5)]
          + [(2.5, [20, 0, 0], 'easeInOutSine')], 'lin')
    for arm, s in (('arm_r', 1), ('arm_l', -1)):
        a.rot(arm, [(0, [-20, 0, 20 * s]), (0.3, [-56, -14 * s, 10 * s], 'easeOutQuad'), (2.5, [-50, -12 * s, 10 * s])], 'lin')
        stretch(a, arm, [(0, 1), (0.3, 1.45), (2.5, 1.4)])
    for leg, s in (('leg_r', 1), ('leg_l', -1)):
        a.rot(leg, [(0, [0, 0, 0]), (0.3, [-24, 0, 10 * s], 'easeOutQuad'), (2.5, [-20, 0, 10 * s])], 'lin')
    a.scale('body', [(0, [1, 1, 1])] + [(round(0.4 + 0.4 * i, 2), [1.05, 0.96, 1.05] if i % 2 else [0.98, 1.03, 0.98]) for i in range(6)], 'lin')
    for brow, sgn in (('brow_r', 1), ('brow_l', -1)):
        a.pos(brow, [(0, [0, 0.6, 0])], 'lin')
        a.rot(brow, [(0, [0, 0, -12 * sgn])], 'lin')
    a.sound(0.25, 'thud')
    return a


# ===================================================================== Ascended Papon's moves (phase three's fight)
# A demigod's poses, none of the chef's: chest out, fists clenched, flying. (BossState.P3_*; lengths in its docstring)

def god(a, t=0):
    """Ascended's face: brows down hard (angry) and the chest out (the body a touch broad)."""
    angry(a, t)
    a.scale('body', [(t, [1.04, 1.03, 1.04])], 'lin')
    return a


def flying_legs(a, length, trail=24):
    for leg, s in (('leg_r', 1), ('leg_l', -1)):
        a.rot(leg, [(0, [trail + 6 * s, 0, 5 * s]), (length / 2, [trail - 6 * s, 0, 5 * s]), (length, [trail + 6 * s, 0, 5 * s])])


def b_a_fly():
    """1.0 s loop. Ascended in the air between attacks: upright, chest out, fists clenched low and ready, legs trailing,
    rising and falling on each wingbeat."""
    a = god(B('a_fly', 1.0, True))
    a.pos('root', [(0, [0, 0, 0]), (0.4, [0, 1.8, 0]), (1.0, [0, 0, 0])])
    a.rot('torso', [(0, [-6, 0, 0]), (0.4, [-10, 0, 0]), (1.0, [-6, 0, 0])])
    for arm, s in (('arm_r', 1), ('arm_l', -1)):
        a.rot(arm, [(0, [-28, 0, 26 * s]), (0.4, [-36, 0, 32 * s]), (1.0, [-28, 0, 26 * s])])
    flying_legs(a, 1.0)
    return a


def b_a_laser():
    """5.5 s (BossState.P3_LASER, 110 t). Ojos de Papa (reworked 2026-10-06, the user: "he leans forward so you know the attack
    is charging, a slight recoil as he uses it"). Fingers to his temples (to 0.6) and he leans in over you, further and
    further as his eyes charge (0.7-1.7: head thrust forward, shaking harder, squashed down like a spring); the shot (1.7)
    throws him back: head snapped up and back, knocked back through the air, arms flung out, stretched tall; then he forces
    himself back into it, leaning into the beams as they burn (to 4.8), jolted back by every surge (a kick each 0.45 s);
    they go out and he sags, head down (to 5.5)."""
    a = god(B('a_laser', 5.5, 'hold'))
    temple_r, temple_l = [-150, -60, 20], [-150, 60, -20]
    shake = [(round(0.7 + 0.1 * i, 2), [temple_r[0] + (4 + i * 0.6 if i % 2 else -4 - i * 0.6), temple_r[1], temple_r[2]]) for i in range(10)]
    shake_l = [(round(0.7 + 0.1 * i, 2), [temple_l[0] + (-4 - i * 0.6 if i % 2 else 4 + i * 0.6), temple_l[1], temple_l[2]]) for i in range(10)]
    a.rot('arm_r', [(0, [-28, 0, 26]), (0.6, temple_r, 'easeOutBack')] + shake + [(1.7, temple_r), (1.8, [40, 0, 78], 'easeOutExpo'),
                    (2.3, [22, 0, 62], 'easeInOutSine'), (4.8, [24, 0, 64]), (5.5, [-28, 0, 26], 'easeInOutSine')], 'lin')
    a.rot('arm_l', [(0, [-28, 0, -26]), (0.6, temple_l, 'easeOutBack')] + shake_l + [(1.7, temple_l), (1.8, [40, 0, -78], 'easeOutExpo'),
                    (2.3, [22, 0, -62], 'easeInOutSine'), (4.8, [24, 0, -64]), (5.5, [-28, 0, -26], 'easeInOutSine')], 'lin')
    stretch(a, 'arm_r', [(0, 1), (0.6, 1.5), (1.7, 1.5), (1.8, 1.3), (5.5, 1)])
    stretch(a, 'arm_l', [(0, 1), (0.6, 1.5), (1.7, 1.5), (1.8, 1.3), (5.5, 1)])
    # the surges: a jolt back, and he leans into it again
    kicks = [round(2.3 + 0.45 * i, 2) for i in range(6)]
    torso = [(0, [-6, 0, 0]), (0.6, [12, 0, 0], 'easeInOutSine'), (1.0, [20, 0, 0], 'easeInOutSine'), (1.5, [28, 0, 0], 'easeInQuad'),
             (1.7, [32, 0, 0]), (1.8, [-30, 0, 0], 'easeOutExpo'), (2.25, [12, 0, 0], 'easeInOutSine')]
    root = [(0, [0, 0, 0]), (0.6, [0, -0.6, -1.0], 'easeInOutSine'), (1.7, [0, -1.4, -2.6], 'easeInQuad'),
            (1.8, [0, 1.2, 4.5], 'easeOutExpo'), (2.25, [0, 0.2, 1.4], 'easeInOutSine')]
    for i, k in enumerate(kicks):
        side = 4 if i % 2 else -4
        torso += [(round(k + 0.05, 2), [-2, side, 0], 'easeOutExpo'), (round(k + 0.4, 2), [12, 0, 0], 'easeInOutSine')]
        root += [(round(k + 0.05, 2), [0, 0.5, 2.6], 'easeOutExpo'), (round(k + 0.4, 2), [0, 0.2, 1.4], 'easeInOutSine')]
    torso += [(4.8, [10, 0, 0]), (5.0, [-8, 0, 0], 'easeOutQuad'), (5.5, [18, 0, 0], 'easeInOutSine')]
    root += [(4.8, [0, 0.2, 1.4]), (5.5, [0, -0.4, 0], 'easeInOutSine')]
    a.rot('torso', torso, 'lin')
    a.pos('root', root, 'lin')
    # squashed down like a spring as he charges, stretched tall by the shot (god()'s broad chest the rest)
    a.scale('body', [(0, [1.04, 1.03, 1.04]), (1.0, [1.07, 1.0, 1.07], 'easeInOutSine'), (1.7, [1.11, 0.95, 1.11], 'easeInQuad'),
                     (1.8, [0.98, 1.12, 0.98], 'easeOutExpo'), (2.2, [1.05, 1.02, 1.05], 'easeInOutSine'), (4.8, [1.05, 1.02, 1.05]),
                     (5.5, [1.04, 1.03, 1.04], 'easeInOutSine')], 'lin')
    flying_legs(a, 5.5, 20)
    a.sound(0.6, 'grunt').sound(1.7, 'roar')
    return a


BEAT = 0.58          # Para Siempre's beat (about 103 bpm), for the conducting


def b_a_duel_fly():
    """1.0 s loop. Back from the band stand with the guitar slung on his belly, flying."""
    a = god(B('a_duel_fly', 1.0, True))
    guitar_slung(a)
    a.pos('root', [(0, [0, 0, 0]), (0.4, [0, 1.6, 0]), (1.0, [0, 0, 0])])
    a.rot('arm_r', [(0, [-40, 0, 40]), (0.5, [-30, 0, 50]), (1.0, [-40, 0, 40])])
    flying_legs(a, 1.0)
    return a


def b_a_shred():
    """1.2 s loop (BossState.P3_DUEL, AI-held). The shred: the guitar slung on his belly (his hands are BossModel's),
    leaning back, knees bouncing, headbanging on every beat."""
    a = god(B('a_shred', 1.2, True))
    guitar_slung(a)
    st = gp('strum')
    a.rot('arm_r', [(0, st[:3])], 'lin')
    stretch(a, 'arm_r', [(0, st[3])])
    a.rot('torso', [(0, [-14, 0, 0]), (0.3, [6, 0, 0], 'easeInQuad'), (0.6, [-14, 0, 0]), (0.9, [6, 0, 0], 'easeInQuad'), (1.2, [-14, 0, 0])])
    a.pos('root', [(0, [0, 0, 0]), (0.3, [0, -1.2, 0]), (0.6, [0, 0, 0]), (0.9, [0, -1.2, 0]), (1.2, [0, 0, 0])])
    for leg, s in (('leg_r', 1), ('leg_l', -1)):
        a.rot(leg, [(0, [-12 if s > 0 else 8, 0, 14 * s]), (0.3, [-20 if s > 0 else 14, 0, 16 * s]), (0.6, [-12 if s > 0 else 8, 0, 14 * s]),
                    (0.9, [-20 if s > 0 else 14, 0, 16 * s]), (1.2, [-12 if s > 0 else 8, 0, 14 * s])])
    return a


def b_a_duel_smash():
    """2.5 s (BossState.P3_DUEL_SMASH, 50 t). He won: the guitar up by its neck in both hands over his head (to 1.0), and
    down over yours (1.2), splintering; he tosses what is left (1.8)."""
    a = god(B('a_duel_smash', 2.5, 'hold'))
    a.scale('p3_guitar_carry', [(0, SHOWN_G), (1.8, SHOWN_G), (1.9, HIDDEN)], 'lin')
    for arm, s in (('arm_r', 1), ('arm_l', -1)):
        a.rot(arm, [(0, [-40, 0, 20 * s]), (0.9, [-200, 0, 10 * s], 'easeInOutSine'), (1.05, [-205, 0, 10 * s]),
                    (1.2, [-70, 0, 10 * s], 'easeInExpo'), (1.8, [-60, 0, 30 * s]), (2.5, [-24, 0, 24 * s], 'easeInOutSine')], 'lin')
        stretch(a, arm, [(0, 1), (0.9, 1.4), (1.2, 1.7), (1.8, 1.3), (2.5, 1)])
    a.rot('torso', [(0, [0, 0, 0]), (0.9, [-26, 0, 0], 'easeInOutSine'), (1.2, [36, 0, 0], 'easeInExpo'), (1.8, [10, 0, 0]), (2.5, [0, 0, 0])], 'lin')
    a.sound(1.2, 'slam')
    return a


def b_a_duel_shame():
    """4.0 s (BossState.P3_DUEL_SHAME, 80 t). You won: he stares at the guitar on his belly, slumps, a hand over his face
    (1.0-2.6) as the stands cheer you; then he straightens, fuming (to 4.0)."""
    a = B('a_duel_shame', 4.0, 'hold')
    guitar_slung(a)
    a.rot('torso', [(0, [0, 0, 0]), (0.6, [24, 0, 0], 'easeOutQuad'), (2.8, [26, 0, 4]), (3.4, [-4, 0, 0], 'easeOutBack'), (4.0, [-4, 0, 0])], 'lin')
    a.rot('arm_r', [(0, [-30, 0, 20]), (1.0, [-150, -50, 10], 'easeInOutSine'), (2.6, [-150, -50, 10]), (3.2, [-20, 0, 20], 'easeInOutSine'),
                    (4.0, [-20, 0, 20])], 'lin')
    stretch(a, 'arm_r', [(0, 1), (1.0, 1.7), (2.6, 1.7), (3.2, 1), (4.0, 1)])
    a.pos('root', [(0, [0, 0, 0]), (0.6, [0, -1.2, 0]), (2.8, [0, -1.2, 0]), (3.4, [0, 0, 0]), (4.0, [0, 0, 0])], 'lin')
    for brow, sgn in (('brow_r', 1), ('brow_l', -1)):
        a.pos(brow, [(0, [0, 0.6, 0]), (3.2, [0, 0.6, 0]), (3.4, [0, -0.8, 0])], 'lin')
        a.rot(brow, [(0, [0, 0, -14 * sgn]), (3.2, [0, 0, -14 * sgn]), (3.4, [0, 0, 18 * sgn])], 'lin')
    a.sound(1.0, 'grunt')
    return a


def b_a_spent():
    """4.0 s (BossState.P3_SPENT, 80 t). Spent: down onto one knee, hands on it, head hung, panting (the body heaving)."""
    a = B('a_spent', 4.0, 'hold')
    a.pos('root', [(0, [0, 0, 0]), (0.4, [0, -4, 0], 'easeOutBounce'), (4.0, [0, -4, 0])], 'lin')
    a.rot('torso', [(0, [0, 0, 0]), (0.4, [32, 0, 0])] + [(round(0.6 + 0.35 * i, 2), [32 if i % 2 else 26, 0, 0]) for i in range(10)], 'lin')
    a.rot('leg_r', [(0, [0, 0, 0]), (0.4, [-80, 0, 6]), (4.0, [-80, 0, 6])], 'lin')
    a.rot('leg_l', [(0, [0, 0, 0]), (0.4, [70, 0, -8]), (4.0, [70, 0, -8])], 'lin')
    for arm, s in (('arm_r', 1), ('arm_l', -1)):
        a.rot(arm, [(0, [-20, 0, 20 * s]), (0.4, [-50, -10 * s, 8 * s]), (4.0, [-50, -10 * s, 8 * s])], 'lin')
        stretch(a, arm, [(0, 1), (0.4, 1.4), (4.0, 1.4)])
    a.scale('body', [(0, [1, 1, 1])] + [(round(0.6 + 0.35 * i, 2), [1.04, 0.97, 1.04] if i % 2 else [0.98, 1.03, 0.98]) for i in range(10)], 'lin')
    for brow, sgn in (('brow_r', 1), ('brow_l', -1)):
        a.pos(brow, [(0, [0, 0.4, 0])], 'lin')
        a.rot(brow, [(0, [0, 0, -12 * sgn])], 'lin')
    a.sound(0.4, 'slam')
    return a


def b_qte_hold_crush():
    """1.0 s loop (QTE: the squeeze). Both fists round you in front of his chest, crushing in pulses."""
    a = god(B('qte_hold_crush', 1.0, True))
    for arm, s in (('arm_r', 1), ('arm_l', -1)):
        a.rot(arm, [(0, [-96, -22 * s, 4 * s]), (0.5, [-96, -34 * s, 2 * s], 'easeInOutSine'), (1.0, [-96, -22 * s, 4 * s], 'easeInOutSine')])
        stretch(a, arm, [(0, 1.6)])
    a.rot('torso', [(0, [-8, 0, 0]), (0.5, [-4, 0, 0]), (1.0, [-8, 0, 0])])
    a.scale('body', [(0, [1.04, 1.03, 1.04]), (0.5, [1.1, 0.98, 1.1]), (1.0, [1.04, 1.03, 1.04])])
    return a


def b_qte_fail_crush():
    """2.0 s (QTE: the squeeze, failed). The squeeze goes all the way (to 1.2: the crack), and he hurls you away (1.3)."""
    a = god(B('qte_fail_crush', 2.0, 'hold'))
    for arm, s in (('arm_r', 1), ('arm_l', -1)):
        a.rot(arm, [(0, [-96, -22 * s, 4 * s]), (1.0, [-96, -44 * s, 0], 'easeInQuad'), (1.2, [-100, -50 * s, 0]),
                    (1.35, [-150, 20 * s, 40 * s], 'easeOutExpo'), (2.0, [-30, 0, 26 * s], 'easeInOutSine')], 'lin')
        stretch(a, arm, [(0, 1.6), (1.2, 1.5), (1.35, 1.8), (2.0, 1)])
    a.rot('torso', [(0, [-8, 0, 0]), (1.2, [6, 0, 0]), (1.35, [-24, 0, 0], 'easeOutExpo'), (2.0, [0, 0, 0])], 'lin')
    a.scale('body', [(0, [1.04, 1.03, 1.04]), (1.2, [1.18, 0.92, 1.18]), (1.35, [1.0, 1.08, 1.0]), (2.0, [1.04, 1.03, 1.04])], 'lin')
    a.sound(1.2, 'crack').sound(1.35, 'whoosh')
    return a


# ---- phase three on foot and in the air, made again and more of it (2026-12-26; boss/Sol, PaponBossEntity.tickP3*)

SKY = dict(hip=[0, 0, 0], at=[0, 0, 0], torso=[-6, 0, 0], r=[-28, 0, 30], rr=1.0, l=[-28, 0, -30], lr=1.0, leg_r=[24, 0, 7], leg_l=[18, 0, -7], body=1.0, wrist=[0, 0, 0], **HOME)
SMASH = dict(hip=[14, 0, 0], at=[0, -2.4, -2.6], torso=[32, 0, 0], **two([-84, 0, 6], 1.75), **HOME, leg_r=[-34, 0, 12], leg_l=[18, 0, -12], body=.78)
RAISED = dict(hip=[-10, 0, 0], at=[0, 1.8, 2.4], torso=[-24, 0, 0], **two([-184, 0, 10], 1.6), **HOME, leg_r=[14, 0, 9], leg_l=[4, 0, -9], body=1.14)


def _re(m, t):
    """A time of a clip, moved with the blows of it: m = ((was, is), ...)."""
    return round(float(np.interp(t, [q[0] for q in m], [q[1] for q in m])), 3)


def _ease(rows, m=((0, 0), (99, 99))): return [(_re(m, t), e, p) for t, e, p in rows]


# the machete of light, a blow at a time (boss/Espada): the wind-up of each is held for as long as he likes (_w, .35 s to get there), and the blow lands .2 s into its own
COIL_R = dict(hip=[4, 46, 6], at=[.8, -2.8, 1.2], torso=[10, 42, 8], r=[-78, 58, 68], rr=1.35, l=[-72, 20, -14], lr=1.25, r_at=[0, 0, 0], l_at=[0, 0, 0], leg_r=[-18, 0, 14], leg_l=[22, 0, -12], body=.86, wrist=[-20, 0, 0])
COIL_L = dict(hip=[4, -48, -6], at=[-.8, -2.6, 1], torso=[12, -46, -8], r=[-80, -74, 40], rr=1.35, l=[24, 0, -64], lr=1.2, r_at=[1.4, 0, -4], l_at=[0, 0, 0], leg_r=[22, 0, 12], leg_l=[-18, 0, -14], body=.88, wrist=[24, 0, 0])
COIL_S = dict(hip=[10, 78, 0], at=[0, -4, 0], torso=[20, 48, 0], r=[-70, 40, 86], rr=1.5, l=[-60, 0, -70], lr=1.4, r_at=[0, 0, 0], l_at=[0, 0, 0], leg_r=[-30, 0, 16], leg_l=[30, 0, -16], body=.78, wrist=[0, 0, 0])


def _held(name, coil, line):                    # (line: what it is)
    a = angry(B(name, 1.6, 'hold'))
    rows = [(0, None, REST), (.2, 'easeOutQuad', dict(coil, body=coil['body'] + .08)), (.35, 'easeInOutSine', coil)]
    for i in range(6): rows.append((.55 + .2 * i, 'easeInOutSine', dict(coil, body=coil['body'] - .012 * (i % 2) - .008 * i, hip=[coil['hip'][0], coil['hip'][1] * (1 + .02 * i), coil['hip'][2]])))
    fa.poses(a, _ease(rows), wrist=None)
    return fought(a, both=True, clear='rl', weapon=None)


def _blow(name, rows, cue):
    a = angry(B(name, .9, 'hold'))
    fa.poses(a, _ease(rows), wrist=None)
    a.sound(.12, cue)
    return fought(a, .2, both=True, clear='rl', weapon=None)


def b_sol_r_w(): return _held('sol_r_w', COIL_R, 'coiled to his right')


def b_sol_l_w(): return _held('sol_l_w', COIL_L, 'coiled to his left')


def b_sol_spin_w(): return _held('sol_spin_w', COIL_S, 'wound right down, his back to you')


def b_sol_down_w(): return _held('sol_down_w', dict(RAISED, leg_r=[-58, 0, 10], leg_l=[-40, 0, -10], wrist=[-30, 0, 0]), 'over his head, his knees up')


def b_sol_r():
    """.9 s. Across from his right: all of him behind it, and wound on past."""
    return _blow('sol_r', [(0, None, COIL_R), (.1, 'easeInQuad', dict(COIL_R, hip=[5, 58, 8], body=.8)), (.2, 'strike', dict(COIL_L, hip=[6, -44, -6], at=[-.8, -1, -3], torso=[14, -40, -8], r=[-84, -66, 40], rr=1.75, body=1.1)), (.34, 'easeOutQuad', dict(COIL_L, hip=[7, -64, -8], body=.9)), (.9, 'easeInOutSine', dict(COIL_L, body=.92))], 'swing')


def b_sol_l():
    """.9 s. And back across, on the way up."""
    return _blow('sol_l', [(0, None, COIL_L), (.1, 'easeInQuad', dict(COIL_L, hip=[5, -60, -8], body=.8)), (.2, 'strike', dict(COIL_R, hip=[-6, 40, 10], at=[.8, 1, -3], torso=[-6, 38, 12], r=[-104, 46, 88], rr=1.8, body=1.14)), (.34, 'easeOutQuad', dict(COIL_R, hip=[-2, 58, 8], r=[-116, 50, 84], body=.94)), (.9, 'easeInOutSine', dict(COIL_R, body=.92))], 'swing')


def b_sol_spin():
    """.9 s. Once and a half round on his heel with the blade out at the end of his arm."""
    out = dict(at=[0, -1.8, 0], torso=[8, 0, 0], r=[-86, 0, 88], rr=1.9, l=[-70, 0, -86], lr=1.6, r_at=[0, 0, 0], l_at=[0, 0, 0], leg_r=[-20, 0, 18], leg_l=[20, 0, -18], body=1.02, wrist=[0, 0, 0])
    return _blow('sol_spin', [(0, None, COIL_S), (.09, 'easeInQuad', dict(out, hip=[6, 10, 0], body=.86)), (.16, None, dict(out, hip=[6, -120, 6])), (.24, None, dict(out, hip=[6, -250, -6])), (.34, None, dict(out, hip=[4, -360, 0])), (.5, 'easeOutQuad', dict(COIL_L, hip=[8, -412, 0], body=.88)), (.9, 'easeInOutSine', dict(COIL_L, hip=[6, -408, 0], body=.92))], 'swing')


def b_sol_down():
    """.9 s. Down with it in both hands, through you and into the sand; and torn out."""
    return _blow('sol_down', [(0, None, dict(RAISED, leg_r=[-58, 0, 10], leg_l=[-40, 0, -10], wrist=[-30, 0, 0])), (.1, 'easeInQuad', dict(RAISED, hip=[-18, 0, 0], torso=[-36, 0, 0], leg_r=[-70, 0, 10], leg_l=[-60, 0, -10], body=1.22, wrist=[-40, 0, 0])), (.2, 'strike', dict(SMASH, wrist=[-40, 0, 0], body=.7)), (.36, 'easeOutQuad', dict(SMASH, body=.9, wrist=[-34, 0, 0])), (.9, 'easeInOutSine', dict(COIL_R, body=.94))], 'grunt')


def b_p3_zapateado():
    """6.4 s (BossState.P3_ZAPATEADO, 128 t: a heel at each of Sol.HEELS). A dancer's back, chin up, thumbs at his belt: a knee up to his chest and down like a hammer, the other, a turn between; the last with
    both and his arms thrown up."""
    a = angry(B('p3_zapateado', 6.4, 'hold'))
    beats = [.9, 1.65, 2.35, 3.05, 3.7, 4.35, 5.0, 5.7]
    belt = dict(r=[6, 34, 46], rr=1.0, l=[6, -34, -46], lr=1.0, **HOME)
    proud = dict(hip=[-3, 0, 0], at=[0, .6, .6], torso=[-12, 0, 0], body=1.07, leg_r=[4, 0, 5], leg_l=[-4, 0, -5], **belt)
    rows = [(0, None, REST), (.3, 'easeOutBack', proud)]
    for i, b in enumerate(beats[:-1]):
        right = i % 2 == 0
        s = 1 if right else -1
        up = dict(proud, hip=[-6, 0, -7 * s], at=[-1.3 * s, 1.2, 1.2], torso=[-15, -12 * s, 6 * s], body=1.12)
        up['leg_r' if right else 'leg_l'] = [-104, 0, 8 * s]
        up['r' if right else 'l'] = [-150, 0, 40 * s]
        up['rr' if right else 'lr'] = 1.35
        down = dict(proud, hip=[5, 0, 5 * s], at=[.9 * s, -2.6, -.8], torso=[8, 10 * s, -5 * s], body=.84)
        down['leg_r' if right else 'leg_l'] = [-8, 0, 6 * s]
        down['leg_l' if right else 'leg_r'] = [20, 0, -9 * s]
        down['r' if right else 'l'] = [-20, 0, 74 * s]
        down['rr' if right else 'lr'] = 1.2
        rows += [(b - .38, 'easeOutQuad', up), (b - .12, 'easeInOutSine', dict(up, body=1.15, at=[-1.5 * s, 1.9, 1.5])), (b, 'strike', down), (b + .16, 'easeOutBack', dict(down, body=1.02, at=[.5 * s, -.6, 0], torso=[-6, 6 * s, 0]))]
    b = beats[-1]
    rows += [(b - .40, 'easeOutQuad', dict(proud, hip=[-8, 0, 0], at=[0, 6.5, 0], torso=[-20, 0, 0], **two([-176, 0, 24], 1.5), leg_r=[-86, 0, 12], leg_l=[-86, 0, -12], body=1.16)), (b - .14, 'easeInOutSine', dict(at=[0, 8, 0], body=1.18)),
             (b, 'strike', dict(hip=[10, 0, 0], at=[0, -3.4, -1], torso=[22, 0, 0], **two([-30, 0, 96], 1.6), leg_r=[-20, 0, 24], leg_l=[-20, 0, -24], body=.74)),
             (b + .28, 'easeOutBack', dict(proud, torso=[-20, 0, 0], **two([-160, 0, 50], 1.5), body=1.1)), (6.4, 'easeInOutSine', REST)]
    fa.poses(a, _ease(rows), wrist=None)
    for b in beats: a.sound(b - .5, 'tell_heavy')
    return fought(a, *beats, both=True, clear='rl', weapon=None)


def b_p3_lucha():
    """.6 s, round and round (BossState.P3_LUCHA, AI-held). Off the ropes: flat out along the air, a forearm across in front of him, the other fist back, his legs one over the other."""
    a = angry(B('p3_lucha', .6, True))
    fly = dict(hip=[58, 0, 0], at=[0, 2, 0], torso=[14, 16, 0], r=[-104, -58, 0], rr=1.7, r_at=[1, 0, -4], l=[34, 0, -52], lr=1.3, l_at=[0, 0, 0], leg_r=[16, 0, 8], leg_l=[34, 0, -8], body=1.12, wrist=[0, 0, 0])
    fa.poses(a, [(0, None, fly), (.15, 'easeInOutSine', dict(fly, hip=[60, 0, 4], leg_r=[24, 0, 8], leg_l=[24, 0, -8])), (.3, 'easeInOutSine', dict(fly, at=[0, 2.5, 0], leg_r=[34, 0, 8], leg_l=[16, 0, -8], body=1.14)),
                 (.45, 'easeInOutSine', dict(fly, hip=[60, 0, -4], leg_r=[24, 0, 8], leg_l=[24, 0, -8])), (.6, 'easeInOutSine', fly)], wrist=None)
    return fought(a, both=True, clear='l', weapon=None)


def b_p3_lucha_codo():
    """1.3 s (La Lucha's last: he is on his way down). The elbow cocked over his head and his whole side behind it (0); in the sand (.15 s); he lies on it a moment; up on it, slaps the sand twice for the count."""
    a = angry(B('p3_lucha_codo', 1.3, 'hold'))
    drop = dict(hip=[24, 0, -46], at=[0, 1, 0], torso=[14, 0, -14], r=[-150, 40, 40], rr=1.0, l=[-20, 0, -80], lr=1.3, **HOME, leg_r=[-30, 0, 16], leg_l=[28, 0, -14], body=1.14, wrist=[0, 0, 0])
    sand = dict(drop, hip=[20, 0, -62], at=[0, -5.4, 0], r=[-60, 0, 30], rr=1.2, l=[-60, 0, -100], body=.76)
    fa.poses(a, [(0, None, drop), (.15, 'strike', sand), (.34, 'easeOutQuad', dict(sand, body=.94, at=[0, -5, 0])), (.60, 'easeInOutSine', dict(sand, hip=[24, 0, -30], at=[0, -4.6, 0], torso=[16, 0, 0], l=[-130, 0, -30], body=.98)),
                 (.70, 'strike', dict(l=[-40, 0, -20], lr=1.7, body=.9)), (.82, 'easeOutQuad', dict(l=[-120, 0, -30], lr=1.3, body=.98)), (.92, 'strike', dict(l=[-40, 0, -20], lr=1.7, body=.9)), (1.3, 'easeInOutSine', dict(REST))], wrist=None)
    return fought(a, .15, both=True, clear='rl', weapon=None)


def b_p3_latigo():
    """5.9 s (BossState.P3_LATIGO, 118 t). Wound down into himself, a whip of light in each fist (to 1.2 s); he opens his arms (1.4 s) and round he goes with them, faster; digs his heels in (3.8 s), leaning back
    against them; and round the other way, harder; cracks both over his head (6.4 s)."""
    m = ((0, 0), (1.42, 1.12), (3.82, 3.1), (6.42, 5.6), (7.0, 5.9))                    # (made slower: when each blow was, when it is)
    a = angry(B('p3_latigo', 5.9, 'hold'))
    wide = dict(at=[0, -2.2, 0], torso=[8, 0, 0], **two([-74, 0, 86], 1.6), **HOME, leg_r=[-10, 0, 18], leg_l=[10, 0, -18], body=.95, wrist=[0, 0, 0])
    rows = [(0, None, REST), (.45, 'easeOutQuad', dict(hip=[8, 40, 0], at=[0, -3.4, 0], torso=[24, 24, 0], **two([-70, -44, 6], 1.1), r_at=[1, 0, -4], l_at=[-1, 0, -4], leg_r=[-14, 0, 14], leg_l=[14, 0, -14], body=.82)),
            (1.22, 'easeInOutSine', dict(hip=[9, 62, 0], at=[0, -3.9, 0], torso=[27, 32, 0], body=.78)), (1.42, 'strike', dict(wide, hip=[0, -30, 0], body=1.1))]
    turn = -30
    t = 1.42
    n = 0
    while t < 3.35:
        t += .32
        n += 1
        turn -= 58 + 9 * n
        rows.append((t, None, dict(wide, hip=[5 * math.cos(n), turn, 5 * math.sin(n)], at=[0, -2.4 + .7 * (n % 2), 0], leg_r=[-26 if n % 2 else 16, 0, 16], leg_l=[16 if n % 2 else -26, 0, -16])))
    stop = turn - 50
    rows += [(3.82, 'easeOutQuad', dict(wide, hip=[-14, stop, 10], at=[0, -3.4, 0], torso=[-8, 20, 6], body=.86, leg_r=[-34, 0, 20], leg_l=[26, 0, -20])), (4.10, 'easeInOutSine', dict(hip=[-16, stop - 12, 12], body=.83))]
    turn, t, n = stop - 12, 4.10, 0
    while t < 5.95:
        t += .27
        n += 1
        turn += 66 + 7 * n
        rows.append((t, None, dict(wide, hip=[6 * math.cos(n), turn, 6 * math.sin(n)], at=[0, -2.4 + .8 * (n % 2), 0], leg_r=[-30 if n % 2 else 18, 0, 16], leg_l=[18 if n % 2 else -30, 0, -16])))
    end = round(turn / 360) * 360
    if end < turn: end += 360
    rows += [(6.28, 'easeOutQuad', dict(RAISED, hip=[-10, end, 0])), (6.42, 'strike', dict(SMASH, hip=[12, end, 0], **two([-70, 0, 40], 1.7))), (7.0, 'easeInOutSine', dict(REST, hip=[0, end + 4, 0]))]
    fa.poses(a, _ease(rows, m), wrist=None)
    a.sound(_re(m, .6), 'tell_heavy').sound(_re(m, 1.35), 'roar_small').sound(_re(m, 3.85), 'grunt').sound(_re(m, 6.3), 'grunt')
    return fought(a, 1.12, 5.6, both=True, clear='rl', weapon=None)


def b_p3_piedra():
    """12.5 s (BossState.P3_PIEDRA, 250 t (over by 240): lit at 1.7 s and every 1.4 s, gone 1.2 s after). Hauled up out of the sand with both arms (to 1.4 s); then he turns the stone under you: a hand laid over it as it lights,
    and brought down shut as it goes; left, right; the last with both."""
    a = angry(B('p3_piedra', 12.5, 'hold'))
    rows = [(0, None, SKY), (.35, 'easeOutQuad', dict(SKY, torso=[34, 0, 0], at=[0, -1.4, -1], **two([-46, 0, 26], 1.8), body=.88)), (.75, 'easeInOutSine', dict(torso=[26, 0, 0], body=.84)),
            (1.35, 'easeOutBack', dict(SKY, torso=[-26, 0, 0], hip=[-8, 0, 0], **two([-168, 0, 52], 1.6), body=1.17))]
    for k in range(7):
        lit = 1.7 + 1.4 * k
        s = 1 if k % 2 == 0 else -1
        both = k == 6
        over = dict(SKY, hip=[4, 16 * s, 0], torso=[16, 20 * s, 0], r=[-112, 0, 26] if s > 0 or both else [-10, 0, 60], l=[-112, 0, -26] if s < 0 or both else [-10, 0, -60], rr=1.7 if s > 0 or both else 1.1, lr=1.7 if s < 0 or both else 1.1, body=1.02)
        rows += [(lit, 'easeInOutSine', over), (lit + .5, 'easeInOutSine', dict(over, hip=[5, -8 * s, 0], torso=[18, -10 * s, 0])),
                 (lit + 1.02, 'easeInOutSine', dict(SKY, hip=[-7, 10 * s, 0], torso=[-20, 14 * s, 0], r=[-176, 0, 26] if s > 0 or both else [-24, 0, 70], l=[-176, 0, -26] if s < 0 or both else [-24, 0, -70], rr=1.55, lr=1.55, body=1.13)),
                 (lit + 1.2, 'strike', dict(SKY, hip=[14, -10 * s, 0], at=[0, -2, -1], torso=[34, -16 * s, 0], r=[-58, 0, 8] if s > 0 or both else [20, 0, 80], l=[-58, 0, -8] if s < 0 or both else [20, 0, -80], rr=1.8, lr=1.8, body=.82))]
    rows += [(12.5, 'easeInOutSine', SKY)]
    fa.poses(a, _ease(rows), wrist=None)
    a.sound(.3, 'grunt').sound(1.3, 'roar').sound(11.0, 'roar_small')
    return fought(a, *[2.9 + 1.4 * k for k in range(7)], both=True, clear='rl', weapon=None)


def b_p3_soles():
    """6.8 s (BossState.P3_SOLES, 136 t: one every .45 s from .9 s). Both hands cupped over his head, a sun coming up in them (to 1 s); then thrown like a ballgame's pitches, right, left, his knee up and his
    whole back in each."""
    a = angry(B('p3_soles', 6.8, 'hold'))
    rows = [(0, None, SKY), (.3, 'easeOutBack', dict(SKY, torso=[-20, 0, 0], **two([-172, 0, 6], 1.5), body=1.1)), (.6, 'easeInOutSine', dict(torso=[-27, 0, 0], body=1.15))]
    for i in range(13):
        t = .9 + .45 * i
        s = 1 if i % 2 == 0 else -1
        near, far = ('r', 'l') if s > 0 else ('l', 'r')
        rows += [(t - .2, 'easeOutQuad', dict(SKY, hip=[-8, 34 * s, 0], torso=[-16, 34 * s, 6 * s], **{near: [-150, 0, 72 * s], near + 'r': 1.45, far: [-92, 0, -14 * s], far + 'r': 1.4, 'leg_' + far: [-82, 0, -8 * s], 'leg_' + near: [26, 0, 8 * s]}, body=1.1)),
                 (t, 'strike', dict(SKY, hip=[14, -34 * s, 0], torso=[26, -36 * s, -6 * s], **{near: [-70, -26 * s, 4 * s], near + 'r': 1.9, far: [30, 0, -52 * s], far + 'r': 1.1, 'leg_' + far: [14, 0, -8 * s], 'leg_' + near: [48, 0, 8 * s]}, body=.9)),
                 (t + .14, 'easeOutQuad', dict(hip=[10, -40 * s, 0], body=.97))]
    rows += [(6.8, 'easeInOutSine', SKY)]
    fa.poses(a, _ease(rows), wrist=None)
    a.sound(.3, 'grunt')
    return fought(a, *[.9 + .45 * i for i in range(13)], both=True, clear='rl', weapon=None)


def b_p3_nopal():
    """4.0 s (BossState.P3_NOPAL, 80 t: 1, 1.7, 2.4, 3.1 s). A fist into the sand to the wrist, and torn up out of it with his shoulder, what grows out there following it; right; left; both."""
    a = angry(B('p3_nopal', 4.0, 'hold'))
    rows = [(0, None, REST)]
    for i, t in enumerate((1.0, 1.7, 2.4, 3.1)):
        s, both = (1, -1, 1, 1)[i], i == 3
        near, far = ('r', 'l') if s > 0 else ('l', 'r')
        hi = {near: [-176, 0, 24 * s], near + 'r': 1.6, far: [-176, 0, -24 * s] if both else [-40, 0, -56 * s], far + 'r': 1.6 if both else 1.1}
        lo = {near: [-62, 0, 4 * s], near + 'r': 1.85, far: [-62, 0, -4 * s] if both else [24, 0, -64 * s], far + 'r': 1.85 if both else 1.1}
        rip = {near: [-140, 0, 60 * s], near + 'r': 1.5, far: [-140, 0, -60 * s] if both else [-20, 0, -50 * s], far + 'r': 1.5 if both else 1.1}
        rows += [(t - .34, 'easeOutQuad', dict(hip=[-10, 14 * s, 0], at=[0, 1.6, 2], torso=[-22, 18 * s, 0], body=1.14, leg_r=[10, 0, 9], leg_l=[-10, 0, -9], **hi)), (t - .12, 'easeInOutSine', dict(hip=[-13, 16 * s, 0], at=[0, 2.3, 2.6], torso=[-28, 20 * s, 0], body=1.17)),
                 (t, 'strike', dict(hip=[18, -8 * s, 0], at=[0, -4.6, -2], torso=[40, -10 * s, 0], body=.74, leg_r=[-44, 0, 14], leg_l=[30, 0, -14], **lo)),                 (t + .27, 'easeOutBack', dict(hip=[-4, 6 * s, 0], at=[0, -1, .6], torso=[-12, 12 * s, 0], body=1.08, leg_r=[-16, 0, 12], leg_l=[14, 0, -12], **rip))]
    rows += [(3.7, 'easeInOutSine', dict(REST, torso=[-10, 0, 0], **two([-24, 0, 60], 1.1))), (4.0, 'easeInOutSine', REST)]
    fa.poses(a, _ease(rows), wrist=None)
    for t in (.5, 1.3, 2.7): a.sound(t, 'tell_heavy')
    a.sound(.95, 'grunt').sound(3.0, 'roar_small')
    return fought(a, 1.0, 1.7, 2.4, 3.1, both=True, clear='rl', weapon=None)


def b_p3_martillazo():
    """6.8 s (BossState.P3_MARTILLAZO, 136 t: down at 1.9, 3.3, 4.7, 6.1 s). Down onto it, both arms round its tail (.7 s), and up with it hanging nose down under him, swinging his weight; over his head with a heave;
    and straight down with it, his knees on its bumper."""
    a = angry(B('p3_martillazo', 6.8, 'hold'))
    hold = dict(SKY, hip=[10, 0, 0], torso=[26, 0, 0], **two([-52, -8, 6], 1.75), leg_r=[-24, 0, 16], leg_l=[-24, 0, -16], body=.98)
    rows = [(0, None, SKY), (.25, 'easeOutQuad', dict(SKY, hip=[40, 0, 0], torso=[10, 0, 0], **two([-120, 0, 20], 1.6), body=1.1)), (.5, 'strike', dict(hold, at=[0, -2, 0], body=.84)), (.75, 'easeOutBack', hold)]
    for t in (1.9, 3.3, 4.7, 6.1):
        rows += [(t - .95, 'easeInOutSine', dict(hold, hip=[8, 0, 9], torso=[24, 0, 6])), (t - .6, 'easeInOutSine', dict(hold, hip=[6, 0, -7], at=[0, 1.4, 1], torso=[14, 0, -4], body=1.1)),
                 (t - .26, 'easeInOutSine', dict(hold, hip=[-8, 0, 0], at=[0, 3, 2], torso=[4, 0, 0], body=1.17, leg_r=[-60, 0, 18], leg_l=[-60, 0, -18])),
                 (t, 'strike', dict(hold, hip=[16, 0, 0], at=[0, -3.4, 0], torso=[38, 0, 0], body=.72, leg_r=[-70, 0, 24], leg_l=[-70, 0, -24])), (t + .3, 'easeOutBack', dict(hold, body=1.02))]
    rows += [(6.55, 'easeInOutSine', dict(SKY, torso=[-14, 0, 0], **two([-140, 0, 70], 1.4), body=1.08)), (6.8, 'easeInOutSine', SKY)]
    fa.poses(a, _ease(rows), wrist=None)
    a.sound(.45, 'grunt')
    for t in (1.9, 3.3, 4.7, 6.1): a.sound(t - .85, 'tell_heavy').sound(t - .22, 'roar_small')
    return fought(a, 1.9, 3.3, 4.7, 6.1, both=True, clear='rl', weapon=None)


# (what he had, made again on the same ticks)

def b_a_combo():
    """3.2 s (BossState.P3_COMBO, 64 t; every time below is .4 s later: his fist hangs back first). Puños de Oro: in on his shoulder (to .3 s), jab, cross, hook (.45, .7, .95), sat down into the uppercut and all the way up out of it (1.4 s), gone (1.9 s), over you with both
    fists knotted (2.05 s) and down through you (2.3 s)."""
    a = god(B('a_combo', 3.2, 'hold'))
    g = dict(hip=[4, 0, 0], torso=[14, 0, 0], r=[-84, 30, 24], rr=.95, l=[-84, -30, -24], lr=.95, **HOME, leg_r=[20, 0, 8], leg_l=[-12, 0, -8], body=1.0, at=[0, -1, 0], wrist=[0, 0, 0])
    fa.poses(a, _ease([
        (0, None, SKY), (0.16, 'easeOutQuad', dict(g, hip=[26, 14, 0], torso=[12, 18, 0], body=1.1, leg_r=[40, 0, 6], leg_l=[30, 0, -6])), (0.74, 'easeInOutSine', dict(g, hip=[2, 34, 0], torso=[10, 30, 0], r=[-60, 48, 30], at=[0, -2, 1.4], body=.88)),
       (0.85, 'strike', dict(g, hip=[8, -28, 0], torso=[16, -28, 0], r=[-92, -10, 2], rr=2.0, at=[0, -1.4, -2.6], body=1.08)), (0.98, 'easeInOutSine', dict(g, hip=[2, -38, 0], torso=[10, -34, 0], l=[-60, -48, -30], at=[0, -2, .6], body=.9)),
       (1.10, 'strike', dict(g, hip=[8, 30, 0], torso=[16, 30, 0], l=[-92, 10, -2], lr=2.0, at=[0, -1.4, -2.8], body=1.08)), (1.23, 'easeInOutSine', dict(g, hip=[2, 52, 4], torso=[10, 40, 6], r=[-80, 30, 92], rr=1.4, at=[0, -2.2, .6], body=.88)),
       (1.35, 'strike', dict(g, hip=[6, -52, -6], torso=[14, -46, -8], r=[-88, -64, 30], rr=1.75, r_at=[1, 0, -4], at=[0, -1.2, -2.2], body=1.05)), (1.62, 'easeInOutSine', dict(g, hip=[14, 26, 8], torso=[34, 26, 8], r=[-10, 10, 30], rr=1.2, at=[0, -5, 1], body=.72, leg_r=[-40, 0, 12], leg_l=[36, 0, -12])),
       (1.80, 'strike', dict(g, hip=[-16, -36, 0], torso=[-28, -30, 0], r=[-182, 0, 6], rr=2.0, l=[16, 0, -40], at=[0, 7, -1], body=1.3, leg_r=[-70, 0, 6], leg_l=[26, 0, -6])), (2.14, 'easeOutQuad', dict(hip=[-10, -14, 0], torso=[-18, -10, 0], at=[0, 4, 0], body=1.08)),
       (2.30, 'easeInOutSine', dict(RAISED, at=[0, 0, 0])), (2.56, 'easeInOutSine', dict(RAISED, hip=[-18, 0, 0], torso=[-34, 0, 0], at=[0, 1, 0], body=1.22, leg_r=[-50, 0, 10], leg_l=[-50, 0, -10])),
       (2.70, 'strike', dict(SMASH, at=[0, -1, -2], leg_r=[30, 0, 10], leg_l=[30, 0, -10])), (2.86, 'easeOutQuad', dict(SMASH, at=[0, -4, -1], body=.7)), (3.20, 'easeInOutSine', dict(REST))]), wrist=None)
    a.sound(.7, 'tell').sound(1.5, 'tell_heavy').sound(2.3, 'tell_heavy')
    for t in (.82, 1.07, 1.32, 1.76, 2.66): a.sound(t, 'swing')
    return fought(a, .85, 1.10, 1.35, 1.80, 2.70, both=True, clear='rl', weapon=None)


def b_a_comet():
    """2.6 s, held (BossState.P3_COMET). Up like a rocket behind his fist (to .7 s); at the top he turns over and pulls everything in, his knuckles behind his ear (1.7 s); and straight down behind them."""
    a = god(B('a_comet', 2.6, 'hold'))
    up = dict(hip=[-4, 0, 0], at=[0, 2, 0], torso=[-8, 20, 0], r=[-182, 0, 4], rr=2.0, l=[20, 0, -24], lr=1.3, **HOME, leg_r=[-70, 0, 6], leg_l=[20, 0, -6], body=1.2, wrist=[0, 0, 0])
    fa.poses(a, [(0, None, dict(SKY, body=.76, at=[0, -3, 0], torso=[20, 0, 0], leg_r=[-60, 0, 10], leg_l=[-60, 0, -10])), (.1, 'strike', up), (.7, 'easeInOutSine', dict(up, body=1.1)),
                 (1.15, 'easeInOutSine', dict(hip=[30, 0, 0], at=[0, 0, 0], torso=[10, 40, 0], r=[-130, 40, 70], rr=1.2, l=[-96, 0, -6], lr=1.6, leg_r=[-60, 0, 8], leg_l=[-30, 0, -8], body=.94)),
                 (1.72, 'easeInOutSine', dict(hip=[42, 0, 0], torso=[12, 50, 0], r=[-126, 52, 82], rr=1.15, body=.84)),
                 (1.86, 'strike', dict(hip=[96, 0, 0], torso=[12, -22, 0], r=[-176, 0, 4], rr=2.0, l=[34, 0, -34], lr=1.4, leg_r=[10, 0, 8], leg_l=[34, 0, -8], body=1.26)), (2.6, None, dict(hip=[96, 0, 0], body=1.22))], wrist=None)
    a.sound(1.0, 'tell_heavy')
    return fought(a, 1.86, both=True, clear='rl', weapon=None)


def b_a_volcan():
    """9.0 s (BossState.P3_VOLCAN, 180 t). Up with both fists over his head (.8 s), down on them (1.1 s); on one knee he beats the ground, a fist after a fist, a ring of it up for each (2.3 to 4.5 s); hauls the whole
    crack round after him with his back (4.6 to 5.4 s); beats it back in (5.6 to 7.7 s); and up, roaring at the sky."""
    a = god(B('a_volcan', 9.0, 'hold'))
    knee = dict(hip=[14, 0, 0], at=[0, -4.4, 0], torso=[34, 0, 0], **two([-52, 0, 8], 1.75), **HOME, leg_r=[-84, 0, 10], leg_l=[66, 0, -10], body=.86, wrist=[0, 0, 0])
    rows = [(0, None, SKY), (.28, 'easeOutQuad', dict(SKY, torso=[24, 0, 0], body=.8, at=[0, -2, 0])), (.76, 'easeOutBack', dict(RAISED, at=[0, 1, 0], leg_r=[-60, 0, 10], leg_l=[-60, 0, -10], body=1.2)), (1.1, 'strike', dict(knee, body=.7)), (1.4, 'easeOutBack', knee), (2.0, 'easeInOutSine', dict(knee, torso=[28, 0, 0]))]
    def beat(t0, t1, step):
        t, i = t0, 0
        while t <= t1:
            s = 1 if i % 2 == 0 else -1
            near, far = ('r', 'l') if s > 0 else ('l', 'r')
            rows.append((t - step * .42, 'easeOutQuad', dict(knee, hip=[4, 12 * s, 0], torso=[2, 20 * s, 5 * s], **{near: [-172, 0, 24 * s], near + 'r': 1.5, far: [-40, 0, -20 * s], far + 'r': 1.5}, body=1.02)))
            rows.append((t, 'strike', dict(knee, hip=[16, -8 * s, 0], torso=[40, -14 * s, -4 * s], **{near: [-52, 0, 4 * s], near + 'r': 1.9, far: [-30, 0, -40 * s], far + 'r': 1.3}, body=.8)))
            t += step
            i += 1
    beat(2.3, 4.45, .43)
    rows += [(4.85, 'easeInOutSine', dict(knee, hip=[8, 58, 8], torso=[24, 40, 8], **two([-50, -30, 40], 1.8), body=.84)), (5.3, 'easeInOutSine', dict(knee, hip=[8, -52, -8], torso=[24, -40, -8], **two([-50, 30, 40], 1.8), body=.94))]
    beat(5.75, 7.5, .35)
    rows += [(7.95, 'easeOutBack', dict(REST, hip=[-6, 0, 0], torso=[-28, 0, 0], **two([-150, 0, 62], 1.6), leg_r=[6, 0, 12], leg_l=[-6, 0, -12], body=1.16)), (8.6, 'easeInOutSine', dict(torso=[-24, 0, 0], body=1.1)), (9.0, 'easeInOutSine', REST)]
    fa.poses(a, _ease(rows), wrist=None)
    a.sound(1.1, 'slam').sound(4.7, 'grunt').sound(7.8, 'roar')
    return fought(a, 1.1, both=True, clear='rl', weapon=None)


def b_a_nova():
    """7.5 s (BossState.P3_NOVA, 150 t: it goes at 6.5 s). Shut like a fist round it, knees up, arms over (.8 s); it swells and he with it, forced open a hand's breadth and dragging himself shut again, each time
    worse; the last pull in (6.3 s); and he is spread across the sky."""
    a = god(B('a_nova', 7.5, 'hold'))
    ball = dict(hip=[12, 0, 0], at=[0, 0, 0], torso=[40, 0, 0], **two([-84, -30, 6], 1.3), r_at=[1.4, 0, -4], l_at=[-1.4, 0, -4], leg_r=[-96, 0, 8], leg_l=[-96, 0, -8], body=.86, wrist=[0, 0, 0])
    rows = [(0, None, SKY), (.3, 'easeOutQuad', dict(SKY, torso=[-20, 0, 0], **two([-120, 0, 80], 1.6), body=1.14)), (.8, 'easeInOutSine', ball)]
    for i, t in enumerate((1.5, 2.4, 3.2, 3.9, 4.5, 5.0, 5.45, 5.85)):
        k = 1 + i * .5
        side = 1 if i % 2 else -1
        rows += [(t, 'easeOutQuad', dict(ball, hip=[12 - 2.5 * k, 0, 4 * k * side], torso=[40 - 8 * k, 6 * k * side, 0], **two([-84, -30 + 8 * k, 6 + 9 * k], 1.3), body=.88 + .035 * k)), (t + .2, 'easeInOutSine', dict(ball, body=.86 - .01 * i))]
    rows += [(6.34, 'easeInOutSine', dict(ball, torso=[48, 0, 0], body=.72)), (6.5, 'strike', dict(SKY, hip=[-10, 0, 0], torso=[-34, 0, 0], **two([-96, 0, 104], 2.0), leg_r=[10, 0, 44], leg_l=[10, 0, -44], body=1.32)), (6.8, 'easeOutQuad', dict(body=1.16)), (7.5, 'easeInOutSine', dict(torso=[-16, 0, 0], **two([-70, 0, 80], 1.6), body=1.0))]
    fa.poses(a, _ease(rows), wrist=None)
    a.sound(0.3, 'grunt').sound(6.4, 'roar')
    return fought(a, 6.5, both=True, clear='rl', weapon=None)


def _kick(rows, t):
    """A flying kick that lands at t: his knee to his chest, his back to you, and his whole length behind his heel."""
    rows += [(t - .55, 'easeOutQuad', dict(SKY, hip=[-6, 60, 0], torso=[10, 34, 0], r=[-60, 30, 40], rr=1.2, l=[-60, 0, -60], lr=1.2, leg_r=[-104, 0, 6], leg_l=[10, 0, -6], body=.86)), (t - .16, 'easeInOutSine', dict(hip=[-8, 74, 0], body=.82)),
             (t, 'strike', dict(SKY, hip=[-52, 8, -12], torso=[-8, -14, 0], r=[30, 0, 60], rr=1.4, l=[20, 0, -80], lr=1.5, leg_r=[-62, 0, 2], leg_l=[64, 0, -10], body=1.24)), (t + .22, 'easeOutQuad', dict(hip=[-44, 0, -8], body=1.08)),
             (t + .6, 'easeOutBack', dict(SKY, torso=[-22, 0, 0], **two([-150, 0, 66], 1.6), body=1.1))]


def b_a_pinata():
    """7.0 s (BossState.P3_PINATA, 140 t). He looks it up and down, turns his shoulder to it; the flying kick (2.2 s); and conducts what falls out of it, an arm to a side."""
    a = god(B('a_pinata', 7.0, 'hold'))
    rows = [(0, None, SKY), (.5, 'easeOutBack', dict(SKY, torso=[-14, -20, 0], r=[-150, 0, 50], rr=1.4, body=1.06)), (1.2, 'easeInOutSine', dict(SKY, torso=[-8, 24, 0], hip=[0, 18, 0]))]
    _kick(rows, 2.2)
    for i in range(6): rows.append((3.3 + .55 * i, 'easeInOutSine', dict(SKY, hip=[0, 16 * (-1) ** i, 7 * (-1) ** i], torso=[-12, 18 * (-1) ** i, 0], **{'r' if i % 2 else 'l': [-160, 0, (60 if i % 2 else -60)], 'l' if i % 2 else 'r': [-60, 0, (-70 if i % 2 else 70)]}, rr=1.5, lr=1.5, body=1.05)))
    rows.append((7.0, 'easeInOutSine', SKY))
    fa.poses(a, _ease(rows), wrist=None)
    a.sound(2.15, 'punch').sound(2.6, 'roar_small')
    return fought(a, 2.2, both=True, clear='rl', weapon=None)


def b_a_pinata_swing():
    """11.0 s (BossState.P3_PINATA_SWING). He calls it down (to 1 s) and pushes it at you, both hands and his chest, each time it comes by him (every 1.4 s from 1.6 s); then the flying kick (8.55 s)."""
    a = god(B('a_pinata_swing', 11.0, 'hold'))
    rows = [(0, None, SKY), (.6, 'easeOutBack', dict(SKY, torso=[-22, 0, 0], **two([-168, 0, 40], 1.6), body=1.14))]
    for i in range(5):
        t = 1.6 + 1.4 * i
        if t > 7.4: break
        s = 1 if i % 2 == 0 else -1
        rows += [(t - .4, 'easeOutQuad', dict(SKY, hip=[-10, 22 * s, 0], torso=[-20, 22 * s, 0], **two([-60, 0, 56], 1.0), body=1.0)), (t - .14, 'easeInOutSine', dict(hip=[-12, 26 * s, 0], body=.94)),
                 (t, 'strike', dict(SKY, hip=[16, -12 * s, 0], torso=[24, -16 * s, 0], **two([-88, 0, 10], 2.0), body=1.1)), (t + .45, 'easeInOutSine', dict(SKY, torso=[4, 0, 0], **two([-50, 0, 40], 1.2)))]
    _kick(rows, 8.55)
    for i in range(3): rows.append((9.5 + .45 * i, 'easeInOutSine', dict(SKY, hip=[0, 14 * (-1) ** i, 6 * (-1) ** i], torso=[-16, 0, 0], **two([-150 + 30 * (i % 2), 0, 62], 1.6), body=1.08)))
    rows.append((11.0, 'easeInOutSine', SKY))
    fa.poses(a, _ease(rows), wrist=None)
    a.sound(8.5, 'punch').sound(8.9, 'roar_small')
    return fought(a, 1.6, 3.0, 4.4, 5.8, 7.2, 8.55, both=True, clear='rl', weapon=None)


def b_a_comet_land():
    """1.5 s (BossState.P3_COMET_LAND, 30 t). In to the elbow (0), flat with it; the rings roll out; he drags his fist out of the sand (.8 s) and comes up with his chest."""
    a = god(B('a_comet_land', 1.5, 'hold'))
    dug = dict(hip=[16, -18, 0], at=[0, -5.6, 0], torso=[42, -20, 0], r=[-46, 0, 4], rr=1.9, l=[34, 0, -86], lr=1.5, **HOME, leg_r=[-84, 0, 8], leg_l=[62, 0, -12], body=.7, wrist=[0, 0, 0])
    fa.poses(a, [(0, None, dug), (.12, 'easeOutBack', dict(dug, body=1.0, at=[0, -4.8, 0])), (.7, 'easeInOutSine', dict(dug, body=.95, torso=[38, -14, 0])), (.95, 'easeOutQuad', dict(dug, hip=[2, 12, 0], torso=[10, 16, 0], r=[-30, 0, 34], rr=1.2, at=[0, -3, .6], leg_r=[-40, 0, 8], leg_l=[30, 0, -10], body=1.06)),
                 (1.22, 'easeOutBack', dict(REST, torso=[-16, 0, 0], **two([-22, 0, 58], 1.15), body=1.1)), (1.5, 'easeInOutSine', REST)], wrist=None)
    a.sound(1.15, 'crack')
    return fought(a, both=True, clear='l', weapon=None)


def b_a_solar():
    """8.5 s (BossState.P3_SOLAR, 170 t). Bent over it as if it weighed what it does, he hauls the sun up behind him an arm's length at a time (to 1.3 s), holds it there shaking (to 4.4 s), and lets you have it
    (4.55 s): both palms, his whole back; it burns, and it pushes him; and it goes out."""
    a = god(B('a_solar', 8.5, 'hold'))
    up = dict(SKY, hip=[-10, 0, 0], torso=[-24, 0, 0], **two([-174, 0, 34], 1.65), body=1.14, at=[0, 1, 1])
    out = dict(SKY, hip=[12, 0, 0], torso=[18, 0, 0], **two([-92, -4, 10], 2.0), r_at=[0, 0, -2], l_at=[0, 0, -2], body=.96, at=[0, -.6, -2], leg_r=[46, 0, 8], leg_l=[34, 0, -8])
    rows = [(0, None, SKY), (.35, 'easeOutQuad', dict(SKY, hip=[8, 0, 0], torso=[36, 0, 0], **two([-24, 0, 34], 1.8), body=.8, at=[0, -2, 0])), (.7, 'easeInOutSine', dict(torso=[20, 0, 0], **two([-96, 0, 60], 1.6), body=.88)), (.95, 'easeInOutSine', dict(torso=[24, 0, 0], body=.84)), (1.3, 'easeOutBack', up)]
    for i in range(9): rows.append((1.65 + .3 * i, 'easeInOutSine', dict(up, torso=[-24 - 1.2 * i, 0, 2 * (-1) ** i], hip=[-10, 0, 1.6 * (-1) ** i], body=1.14 + .008 * i)))
    rows += [(4.32, 'easeInOutSine', dict(up, hip=[-16, 0, 0], torso=[-38, 0, 0], body=1.24)), (4.55, 'strike', dict(out, body=.86, torso=[28, 0, 0]))]
    for i in range(6): rows.append((4.9 + .33 * i, 'easeInOutSine', dict(out, at=[0, -.6, -2 + 1.6 * (i % 2)], torso=[18 - 8 * (i % 2), 0, 0], body=.96 + .05 * (i % 2))))
    rows += [(6.95, 'easeOutQuad', dict(SKY, hip=[-6, 0, 0], torso=[-16, 0, 0], **two([-60, 0, 70], 1.3))), (7.6, 'easeInOutSine', dict(SKY, torso=[14, 0, 0], body=.95)), (8.5, 'easeInOutSine', SKY)]
    fa.poses(a, _ease(rows), wrist=None)
    a.sound(.3, 'grunt').sound(1.2, 'roar').sound(4.4, 'roar')
    return fought(a, 4.55, both=True, clear='rl', weapon=None)


def b_a_conduct():
    """8.0 s (BossState.P3_MARIACHI, 160 t). He conducts them at you with all of him: a sweep of an arm for the trumpets, the other for the strings, both fists for the bass; his hips on the beat; the last bar thrown
    at you with both hands."""
    a = god(B('a_conduct', 8.0, 'hold'))
    rows, t, i = [(0, None, SKY), (.3, 'easeOutBack', dict(SKY, torso=[-16, 0, 0], **two([-160, 0, 44], 1.5), body=1.1))], .3 + BEAT, 0
    while t < 7.0:
        s = 1 if i % 2 == 0 else -1
        near, far = ('r', 'l') if s > 0 else ('l', 'r')
        if i % 3 == 2:
            wind, hit = dict(SKY, torso=[-22, 0, 0], **two([-172, 0, 20], 1.5), body=1.14), dict(SKY, hip=[8, 0, 0], at=[0, -2.4, -1], torso=[26, 0, 0], **two([-64, 0, 34], 1.7), body=.82)
        else:
            wind = dict(SKY, hip=[0, 26 * s, 6 * s], torso=[-10, 26 * s, 8 * s], **{near: [-120, 20 * s, 96 * s], near + 'r': 1.5, far: [-46, 0, -46 * s], far + 'r': 1.1}, body=1.08)
            hit = dict(SKY, hip=[4, -26 * s, -8 * s], at=[1.6 * s, -1.2, -1], torso=[12, -30 * s, -8 * s], **{near: [-92, -20 * s, 6 * s], near + 'r': 1.9, far: [-20, 0, -80 * s], far + 'r': 1.3}, body=.92)
        rows += [(t - .22, 'easeInOutSine', wind), (t, 'strike', hit)]
        t += BEAT
        i += 1
    rows += [(7.35, 'easeOutQuad', dict(SKY, torso=[-26, 0, 0], **two([-178, 0, 30], 1.6), body=1.16)), (7.55, 'strike', dict(SKY, torso=[24, 0, 0], **two([-88, 0, 12], 1.9), body=.88)), (8.0, 'easeInOutSine', SKY)]
    fa.poses(a, _ease(rows), wrist=None)
    a.sound(.2, 'roar_small')
    return fought(a, both=True, clear='rl', weapon=None)


def b_a_braziers():
    """5.5 s (BossState.P3_BRAZIERS, 110 t). He calls them up, all round the bowl (to 1 s); then hooks them down at you out of the sky, right, left, a body blow behind each; at 2.6 s both arms drawn in: the ring shuts."""
    a = god(B('a_braziers', 5.5, 'hold'))
    rows = [(0, None, SKY), (.3, 'easeOutQuad', dict(SKY, torso=[24, 0, 0], **two([-40, 0, 20], 1.2), body=.84)), (.85, 'easeOutBack', dict(SKY, hip=[-10, 0, 0], torso=[-26, 0, 0], **two([-150, 0, 84], 1.7), body=1.18))]
    def hooks(t0, t1):
        t, i = t0, 0
        while t <= t1:
            s = 1 if i % 2 == 0 else -1
            near, far = ('r', 'l') if s > 0 else ('l', 'r')
            rows.append((t, 'strike', dict(SKY, hip=[8, -20 * s, 0], torso=[20, -26 * s, 0], **{near: [-70, -20 * s, 20 * s], near + 'r': 1.8, far: [-168, 0, -52 * s], far + 'r': 1.5}, body=.93)))
            t += .27
            i += 1
    hooks(1.15, 2.2)
    rows += [(2.45, 'easeOutQuad', dict(SKY, torso=[-22, 0, 0], **two([-88, 0, 104], 1.8), body=1.15)), (2.62, 'strike', dict(SKY, torso=[14, 0, 0], **two([-84, -20, 10], 1.5), body=.86)), (3.05, 'strike', dict(SKY, torso=[20, 0, 0], **two([-80, -28, 6], 1.4), body=.82)), (3.5, 'strike', dict(SKY, torso=[26, 0, 0], **two([-76, -34, 4], 1.3), body=.78))]
    hooks(4.2, 5.0)
    rows.append((5.5, 'easeInOutSine', SKY))
    fa.poses(a, _ease(rows), wrist=None)
    a.sound(.6, 'roar').sound(2.4, 'grunt')
    return fought(a, both=True, clear='rl', weapon=None)


def b_a_sombrero():
    """8.5 s (BossState.P3_SOMBRERO: 1.1, 2.1, 3.1 s). A discus thrower's turn for each: coiled round to his heel, all the way round and it is gone off the end of his arm; then he herds them, arms wide, leaning with
    them; and tips one back onto his head."""
    a = god(B('a_sombrero', 8.5, 'hold'))
    rows, turn = [(0, None, SKY)], 0
    for t in (1.1, 2.1, 3.1):
        coil = dict(SKY, hip=[6, turn + 70, 6], torso=[16, 44, 6], r=[-66, 60, 70], rr=1.4, l=[-86, 0, -30], lr=1.3, body=.84, at=[0, -2, 0])
        rows += [(t - .45, 'easeOutQuad', coil), (t - .22, 'easeInOutSine', dict(coil, hip=[7, turn + 82, 7], body=.8))]
        turn -= 360
        rows += [(t, 'strike', dict(SKY, hip=[2, turn + 40, -6], torso=[4, -30, -8], r=[-88, -30, 60], rr=2.0, l=[0, 0, -84], lr=1.4, body=1.12)), (t + .22, 'easeOutQuad', dict(hip=[4, turn, -4], torso=[8, -20, -4], body=1.0))]
    for i in range(6): rows.append((3.9 + .6 * i, 'easeInOutSine', dict(SKY, hip=[0, turn + 24 * (-1) ** i, 9 * (-1) ** i], torso=[-6, 16 * (-1) ** i, 8 * (-1) ** i], **two([-84, 0, 88], 1.6), at=[1.5 * (-1) ** i, .6, 0])))
    rows += [(7.7, 'easeOutBack', dict(SKY, hip=[0, turn, 0], torso=[-14, 0, 0], r=[-178, -10, 6], rr=1.5, l=[-20, 0, -50], body=1.08)), (8.0, 'easeInOutSine', dict(torso=[12, 0, 0], body=.96)), (8.5, 'easeInOutSine', dict(SKY, hip=[0, turn, 0]))]
    fa.poses(a, _ease(rows), wrist=None)
    for t in (1.1, 2.1, 3.1): a.sound(t - .4, 'tell_heavy')
    return fought(a, 1.1, 2.1, 3.1, both=True, clear='rl', weapon=None)


def b_a_calaveras():
    """9.5 s (BossState.P3_CALAVERAS). He raises them as you would a curtain, low, slow, his fingers last (to 1.4 s); stirs them round you; and from 3 s sends them in, a hand flung out for each, left and right."""
    a = god(B('a_calaveras', 9.5, 'hold'))
    rows = [(0, None, SKY), (.4, 'easeInOutSine', dict(SKY, torso=[30, 0, 0], **two([-34, 0, 18], 1.7), body=.86)), (1.4, 'easeInOutSine', dict(SKY, hip=[-8, 0, 0], torso=[-22, 0, 0], **two([-152, 0, 48], 1.6), body=1.14))]
    for i in range(3): rows.append((1.8 + .4 * i, 'easeInOutSine', dict(SKY, hip=[0, 12 * (-1) ** i, 5 * (-1) ** i], torso=[-6, 14 * (-1) ** i, 0], **two([-112, 0, 64 + 26 * (i % 2)], 1.5))))
    t, i = 3.0, 0
    while t < 8.9:
        s = 1 if i % 2 == 0 else -1
        near, far = ('r', 'l') if s > 0 else ('l', 'r')
        rows += [(t - .18, 'easeInOutSine', dict(SKY, hip=[-4, 18 * s, 0], torso=[-8, 22 * s, 0], **{near: [-126, 30 * s, 60 * s], near + 'r': 1.3, far: [-60, 0, -44 * s], far + 'r': 1.2}, body=1.05)),
                 (t, 'strike', dict(SKY, hip=[8, -14 * s, 0], torso=[16, -22 * s, 0], **{near: [-92, -8 * s, 6 * s], near + 'r': 1.9, far: [-20, 0, -60 * s], far + 'r': 1.1}, body=.93))]
        t += .4
        i += 1
    rows.append((9.5, 'easeInOutSine', SKY))
    fa.poses(a, _ease(rows), wrist=None)
    a.sound(1.2, 'roar_small')
    return fought(a, both=True, clear='rl', weapon=None)


# ===================================================================== phase four: Dia de los Muertos
# The ritual (BossState.P4_*, beats p4.* from his lines: gen_boss_voice.beats) and El Rey de los Muertos's moves (b_d_*).
# The spirit hammer (spirit_hammer, off hand_r down the arm's line: a femur 20 px long, the head 27 px past the fist) is shown
# by client/BossModel while PaponBossEntity.spiritProp is 1, so every pose here keeps it off the floor unless it is slamming:
# the arm up, forward or out, never hanging.

HAM_CARRY = [-150, 8, 40]      # the hammer up and out at his right shoulder, ready
HAM_UP = [-176, 0, 14]         # raised straight up
HAM_BACK = [-212, 0, 10]       # wound up behind his head
HAM_SLAM = [-60, 0, 6]         # its head on the floor in front of him


def p4_beat(key, default):
    """A beat in TICKS (the Java's VoiceLines.beat), for beats defined from another one."""
    return VOICE_BEATS.get(key, default)


def hammer_arm(a, keys, stretch_keys=None):
    a.rot('arm_r', keys, 'lin')
    if stretch_keys:
        stretch(a, 'arm_r', stretch_keys)


# ---- the Final Guardian's awakening (2026-10-04, reworked to the user's script; beats p4.* from his lines)

PANT = 0.42            # a breath in and out, hurt


def pants(t0, t1, hard=1.0):
    """The body heaving with each breath, from t0 to t1."""
    keys = []
    i = 0
    t = t0
    while t <= t1:
        k = 0.05 * hard
        keys.append((round(t, 2), [1 + k, 1 - k * 0.8, 1 + k] if i % 2 else [1 - k * 0.4, 1 + k * 0.6, 1 - k * 0.4]))
        t += PANT
        i += 1
    return keys


def pained(a, t0, t1=None):
    """Brows up in the middle: hurting."""
    for brow, sgn in (('brow_r', 1), ('brow_l', -1)):
        a.pos(brow, [(t0, [0, 0.8, 0])] + ([(t1, [0, 0.8, 0])] if t1 else []), 'lin')
        a.rot(brow, [(t0, [0, 0, -14 * sgn])] + ([(t1, [0, 0, -14 * sgn])] if t1 else []), 'lin')


def walk_legs(a, t0, t1, cycle=1.4, swing=20):
    for leg, sgn in (('leg_r', 1), ('leg_l', -1)):
        keys = []
        t, i = t0, 0
        while t <= t1 + 1e-6:
            keys.append((round(t, 2), [swing * sgn * (1 if i % 2 == 0 else -1), 0, 4 * sgn]))
            t += cycle / 2
            i += 1
        keys.append((round(t1 + 0.3, 2), [0, 0, 4 * sgn]))
        a.rot(leg, keys)


SCAR_L = [-45, 44, -6]          # his left hand flat over the scar (low on his front)
CHIN_R = [-112, -42, 0]         # right hand to his chin
HEART_R = [-82, -52, 6]         # right hand on his heart
SCAR_R = [-50, -44, 6]          # ...low, over the scar: his heart, and his mouth left clear (scene 5)
PALM_UP_R = [-78, -8, 34]       # right hand out, palm up, toward someone
POINT_UP_R = [-158, 0, 18]      # pointing at the sky


@clean()
def b_p4_fall():
    """BossState.P4_FALL. The hit (0): flung back through the air (the entity flies him, 0-0.7), down flat on his back with a
    squash (p4.land), the skid; flat out, arms flung wide, chest heaving; he pushes up onto his right elbow (p4.elbow),
    looks down at himself (p4.look), and the scar tears open an end at a time (p4.rip), his left arm thrown clear of it each time; "Huh... it reopened, didn't
    it." (p4.scar) with a pained breath of a laugh, still on his elbow; the hand goes to it when we are looking at his singer (p4.jaw)."""
    land, elbow, look, rip, line, jaw, end = (beat('p4.' + n, d) for n, d in (('land', 14), ('elbow', 60), ('look', 80), ('rip', 90), ('scar', 122), ('jaw', 164), ('fall_end', 237)))
    a = B('p4_fall', end, 'hold')
    a.scale('blood', [(0, SHOWN), (end, SHOWN)], 'lin')
    up = round(elbow + 0.5, 2)
    a.rot('root', [(0, [0, 0, 0]), (0.06, [-12, 0, 0], 'easeOutQuad'), (round(land - 0.05, 2), [-64, 0, 0], 'easeInQuad'), (land, [-88, 0, 0]),
                   (round(land + 0.08, 2), [-83, 0, 0]), (round(land + 0.2, 2), [-88, 0, 3]), (round(land + 0.32, 2), [-88, 0, -2]),
                   (round(land + 0.5, 2), [-88, 0, 0]), (elbow, [-88, 0, 0]), (up, [-52, 0, 8], 'easeInOutSine'), (end, [-50, 0, 8])], 'lin')
    a.pos('root', [(0, [0, 0, 0]), (round(land - 0.1, 2), [0, 1.8, 0]), (land, [0, 3.2, 0]), (elbow, [0, 3.2, 0]), (up, [0, 2.6, 0]),
                   (end, [0, 2.6, 0])], 'lin')
    a.rot('torso', [(0, [0, 0, 0]), (0.05, [34, 0, 0], 'easeOutExpo'), (round(land - 0.1, 2), [22, 0, 0]), (land, [-8, 0, 0], 'easeOutQuad'),
                    (elbow, [0, 0, 0]), (up, [10, 0, 0]), (look, [30, 0, 0], 'easeInOutSine'), (rip, [30, 0, 0]), (round(rip + .1, 2), [17, 0, 3], 'easeOutQuad'), (round(rip + .4, 2), [26, 0, 0], IO), (round(rip + .55, 2), [18, 0, 3], 'easeOutQuad'), (round(rip + .85, 2), [27, 0, 0], IO), (round(rip + 1.0, 2), [20, 0, 2], 'easeOutQuad'), (round(line - 0.1, 2), [28, 0, 0], IO),
                    (round(line + 0.3, 2), [22, 0, -4], 'easeInOutSine'), (end, [26, 0, -2])], 'lin')
    a.rot('arm_r', [(0, [-20, 0, 20]), (0.05, [-80, 20, 30], 'easeOutExpo'), (round(land - 0.1, 2), [-40, 0, 80]),
                    (round(land + 0.1, 2), [-8, 0, 106], 'easeOutQuad'), (elbow, [-8, 0, 102]), (up, [36, 0, 34], 'easeInOutSine'),
                    (end, [38, 0, 34])], 'lin')
    stretch(a, 'arm_r', [(0, 1), (elbow, 1), (up, 1.45), (end, 1.45)])
    a.rot('arm_l', [(0, [-20, 0, -20]), (0.05, [-80, -20, -30], 'easeOutExpo'), (round(land - 0.1, 2), [-40, 0, -80]),
                    (round(land + 0.1, 2), [-8, 0, -106], 'easeOutQuad'), (round(rip - .02, 2), [-8, 0, -96]), (round(rip + .1, 2), [-34, 0, -128], 'easeOutQuad'), (round(rip + .45, 2), [-30, 0, -112]),
                    (round(rip + .55, 2), [-36, 0, -130], 'easeOutQuad'), (round(rip + .9, 2), [-30, 0, -112]), (round(rip + 1.0, 2), [-36, 0, -128], 'easeOutQuad'), (round(rip + 1.6, 2), [-24, 0, -86], IO), (jaw, [-24, 0, -84]),
                    (round(jaw + .8, 2), SCAR_L, 'easeInOutSine'), (end, [SCAR_L[0] - 2, SCAR_L[1], SCAR_L[2]])], 'lin')
    stretch(a, 'arm_l', [(0, 1), (jaw, 1), (round(jaw + .8, 2), 1.3), (end, 1.3)])
    a.pos('arm_l', [(0, [0, 0, 0]), (jaw, [0, 0, 0]), (round(jaw + .8, 2), [0, 0, -4], IO), (end, [0, 0, -4])], 'lin')
    for leg, sgn in (('leg_r', 1), ('leg_l', -1)):
        a.rot(leg, [(0, [0, 0, 0]), (0.05, [-40, 0, 6 * sgn], 'easeOutExpo'), (round(land - 0.1, 2), [-50, 0, 10 * sgn]),
                    (round(land + 0.1, 2), [-20, 0, 18 * sgn]), (elbow, [-22, 0, 18 * sgn]), (up, [-40 if sgn > 0 else -10, 0, 14 * sgn]),
                    (end, [-40 if sgn > 0 else -10, 0, 14 * sgn])], 'lin')
    a.scale('body', [(0, [1, 1, 1]), (0.05, [1.1, 0.88, 1.1], 'easeOutExpo'), (round(land - 0.05, 2), [1, 1, 1]), (land, [1.24, 0.78, 1.24]),
                     (round(land + 0.15, 2), [0.96, 1.04, 0.96], 'easeOutQuad')] + pants(round(land + 0.3, 2), end, 1.3), 'lin')
    still_brows(a)
    return a


@clean()
def b_p4_riseup():
    """BossState.P4_RISEUP. From his elbow over onto a knee (p4.knee), his right hand on it, head hanging; the cough
    (p4.cough): doubled over, twice, the back of his left hand to his mouth, then back over the scar; up onto his feet,
    unsteady, hunched; "Do you want to know... how I got this scar?" (p4.howgot), his head coming up to you, a lopsided
    smile, the right hand opening toward you."""
    knee, cough, line, end = beat('p4.knee', 16), beat('p4.cough', 36), beat('p4.howgot', 52), beat('p4.riseup_end', 110)
    a = B('p4_riseup', end, 'hold')
    a.scale('blood', [(0, SHOWN), (end, SHOWN)], 'lin')
    stand = round(line - 0.3, 2)
    a.rot('root', [(0, [-50, 0, 8]), (round(knee * 0.5, 2), [-60, 0, -30], 'easeInOutSine'), (knee, [0, 0, -6], 'easeInOutSine'),
                   (stand, [0, 0, -4]), (round(stand + 0.4, 2), [5, 0, 4], 'easeInOutSine'), (round(stand + 0.8, 2), [3, 0, -3]), (end, [3, 0, 2])], 'lin')
    a.pos('root', [(0, [0, 2.6, 0]), (round(knee * 0.5, 2), [0, 1.6, 0]), (knee, [0, -4.2, 0], 'easeInOutSine'), (round(stand - 0.5, 2), [0, -4.2, 0]),
                   (stand, [0, -0.8, 0], 'easeInOutSine'), (end, [0, -0.6, 0])], 'lin')
    c2 = round(cough + 0.35, 2)
    a.rot('torso', [(0, [26, 0, -2]), (knee, [34, 0, 0], 'easeInOutSine'), (round(cough - 0.1, 2), [30, 0, 0]), (cough, [52, 0, 0], 'easeOutExpo'),
                    (round(cough + 0.2, 2), [36, 0, 0]), (c2, [50, 0, 0], 'easeOutExpo'), (round(c2 + 0.3, 2), [34, 0, 0]),
                    (stand, [24, 0, 0]), (line, [18, 0, 0]), (round(line + 0.6, 2), [6, 0, 0], 'easeInOutSine'), (end, [8, 0, 0])], 'lin')
    a.rot('arm_r', [(0, [38, 0, 34]), (round(knee * 0.5, 2), [6, 0, 62], 'easeInOutSine'), (knee, [-40, -10, 10], 'easeInOutSine'), (stand, [-40, -10, 10]), (round(stand + 0.4, 2), [-14, 0, 20]),
                    (round(line + 0.8, 2), [-14, 0, 20]), (round(line + 1.3, 2), PALM_UP_R, 'easeInOutSine'), (end, PALM_UP_R)], 'lin')
    stretch(a, 'arm_r', [(0, 1.45), (round(knee * 0.5, 2), 1.0), (knee, 1.05), (stand, 1.05), (round(stand + 0.4, 2), 1), (round(line + 1.3, 2), 1.3), (end, 1.3)])
    a.rot('arm_l', [(0, SCAR_L), (round(cough - 0.15, 2), SCAR_L), (cough, [-92, 25, 0], 'easeOutExpo'), (round(c2 + 0.35, 2), [-92, 25, 0]),
                    (round(c2 + 0.8, 2), SCAR_L, 'easeInOutSine'), (round(line + .55, 2), SCAR_L), (round(line + 1.15, 2), [-14, 0, -46], 'easeInOutSine'), (end, [-14, 0, -46])], 'lin')
    stretch(a, 'arm_l', [(0, 1.3), (round(knee * 0.6, 2), 1.0), (round(cough - 0.15, 2), 1.0), (cough, 1.5), (round(c2 + 0.35, 2), 1.6), (round(c2 + 0.8, 2), 1.3), (round(line + .55, 2), 1.3), (round(line + 1.15, 2), 1), (end, 1)])
    a.pos('arm_l', [(0, [0, 0, -4]), (round(line + .55, 2), [0, 0, -4]), (round(line + 1.15, 2), [0, 0, 0], IO), (end, [0, 0, 0])], 'lin')
    for leg, sgn in (('leg_r', 1), ('leg_l', -1)):
        a.rot(leg, [(0, [-40 if sgn > 0 else -10, 0, 14 * sgn]), (knee, [-80 if sgn > 0 else 70, 0, 6 * sgn], 'easeInOutSine'),
                    (round(stand - 0.5, 2), [-80 if sgn > 0 else 70, 0, 6 * sgn]), (stand, [-6, 0, 8 * sgn], 'easeInOutSine'), (end, [-4, 0, 8 * sgn])], 'lin')
    a.scale('body', pants(0, end, 1.1), 'lin')
    still_brows(a)
    return a


def breathing(a, end, deep=.012, every=2.6):
    """In and out, all the way through: a man standing still, not a statue."""
    n = max(1, round(end / every))
    a.scale('body', [(0, [1, 1, 1])] + [(round(end * (i + k) / n, 2), [1 + deep * .6 * h, 1 + deep * h, 1 + deep * h], IO) for i in range(n) for k, h in ((.42, 1), (1, 0))], 'lin')


@clean()
def b_p4_ignis():
    """BossState.P4_IGNIS (boss/TaleScene). His right hand goes behind his back and comes round with something (p4.head_out): Ignis's head, held up beside his face like a
    bowling ball he won. On "but nothing notable" it goes up, over, and is caught (p4.toss, p4.catch; client/BossRenderer turns it). "Did he say anything about me?"
    (p4.askme): in close, a hand on his heart. He knows. A long smirk (p4.smirk); "Of course he did. He can't keep my name out of his mouth." with the head wagged to say it;
    and over his shoulder with it (p4.throw), without a look at where it goes."""
    out, line, toss, catch, ask, smirk, sure, thr, end = (beat('p4.' + n, d) for n, d in (('head_out', 26), ('ignis', 50), ('toss', 132), ('catch', 148), ('askme', 173), ('smirk', 219), ('ofcourse', 239), ('throw', 349), ('ignis_end', 380)))
    a = B('p4_ignis', end, 'hold')
    a.scale('blood', [(0, SHOWN), (end, SHOWN)], 'lin')
    show = [-40, 0, 112]
    near = lambda x, z: [show[0] + x, 0, show[2] + z]
    turn = [(round(line + 0.5 + 1.3 * i, 2), near(6 if i % 2 else -4, 4 if i % 2 else -3), IO) for i in range(int((toss - line - 1.2) / 1.3))]
    name = sure + 3.55                                       # "...MY NAME out of his mouth": the head says it
    wag = [(round(name + .14 * i, 2), near(-6, 9 if i % 2 else -5), IO) for i in range(9)]
    a.rot('arm_r', [(0, PALM_UP_R), (0.25, [10, -10, 30], IO), (0.6, [62, 20, 24], IO), (round(out - 0.05, 2), [60, 24, 20]), (round(out + 0.55, 2), show, 'easeOutBack')] + turn
          + [(round(toss - .22, 2), near(8, -16), IO), (round(toss + .08, 2), near(-6, 16), 'easeOutQuad'), (round(catch - .1, 2), near(0, 8), IO), (round(catch + .1, 2), near(8, -15), 'easeOutQuad'), (round(catch + .4, 2), show, IO),
             (round(ask - .3, 2), show), (round(ask + .4, 2), near(-6, -8), IO), (round(smirk, 2), near(-6, -8)), (round(smirk + .6, 2), near(2, 5), IO), (round(name - .25, 2), near(2, 4))] + wag
          + [(round(thr - .62, 2), near(-4, 0), IO), (round(thr - .3, 2), near(10, -20), IO), (thr, [-14, 0, 158], 'easeInQuad'), (round(thr + .14, 2), [6, 0, 164], 'easeOutQuad'), (round(thr + .75, 2), [-10, 0, 22], IO), (end, [-10, 0, 20])], 'lin')
    stretch(a, 'arm_r', [(0, 1.3), (0.6, 1.2), (round(out + 0.55, 2), 1.6), (round(thr - .3, 2), 1.55), (thr, 1.8), (round(thr + .75, 2), 1), (end, 1)])
    a.rot('arm_l', [(0, [-14, 0, -46]), (1.0, [-10, 0, -20], IO), (round(ask - .35, 2), [-10, 0, -20]), (round(ask + .35, 2), SCAR_L, IO), (round(smirk + .3, 2), SCAR_L), (round(smirk + .9, 2), [-10, 0, -20], IO),
                    (round(sure - .1, 2), [-10, 0, -20]), (round(sure + .35, 2), [-34, 0, -52], 'easeOutBack'), (round(sure + 1.4, 2), [-32, 0, -50]), (round(sure + 2.0, 2), [-10, 0, -20], IO), (end, [-10, 0, -20])], 'lin')
    stretch(a, 'arm_l', [(0, 1), (round(ask - .35, 2), 1), (round(ask + .35, 2), 1.3), (round(smirk + .3, 2), 1.3), (round(smirk + .9, 2), 1), (end, 1)])
    a.pos('arm_l', [(0, [0, 0, 0]), (round(ask - .35, 2), [0, 0, 0]), (round(ask + .35, 2), [0, 0, -4], IO), (round(smirk + .3, 2), [0, 0, -4]), (round(smirk + .9, 2), [0, 0, 0], IO), (end, [0, 0, 0])], 'lin')
    a.rot('torso', [(0, [8, 0, 0]), (0.6, [14, -16, 0], IO), (round(out + 0.55, 2), [-2, 8, 0], 'easeOutBack'), (round(line + 1.2, 2), [-5, 6, 2], IO), (round(toss - .3, 2), [-4, 6, 2]), (round(toss - .12, 2), [3, 6, 3], IO), (round(toss + .15, 2), [-9, 6, 0], 'easeOutQuad'),
                    (round(catch - .05, 2), [-8, 6, 0]), (round(catch + .14, 2), [2, 6, 3], 'easeOutQuad'), (round(catch + .5, 2), [-3, 4, 0], IO), (round(ask - .2, 2), [-2, 2, 0]), (round(ask + .5, 2), [10, -5, 7], IO), (smirk, [10, -5, 7]), (round(smirk + .75, 2), [-6, 4, -4], IO),
                    (round(sure - .05, 2), [-6, 4, -4]), (round(sure + .3, 2), [2, 0, 4], 'easeOutBack'), (round(name - .3, 2), [-1, 5, 2], IO), (round(name + 1.2, 2), [-4, 7, 3], IO), (round(thr - .3, 2), [2, 6, 0], IO), (round(thr + .1, 2), [-7, -6, 0], 'easeOutQuad'), (end, [0, 0, 0], IO)], 'lin')
    a.scale('body', pants(0, round(line, 2), 0.6) + [(end, [1, 1, 1])], 'lin')
    still_brows(a)
    return a


def hover(a, t0, t1, end, trail=12):
    """Off the ground between t0 and t1: his legs let go and hang, and take his weight again."""
    for leg, s in (('leg_r', 1), ('leg_l', -1)):
        k = [(0, [0, 0, 4 * s]), (t0, [0, 0, 4 * s]), (t0 + 1.6, [trail + 5 * s, 0, 5 * s], IO)]
        t, i = t0 + 3.2, 0
        while t < t1 - .8:
            k.append((round(t, 2), [trail + (5 if i % 2 else -5) * s, 0, 5 * s], IO))
            t, i = t + 1.6, i + 1
        a.rot(leg, k + ([(t1, [0, 0, 6 * s], IO)] if t1 < end else []) + [(end, [0, 0, 6 * s] if t1 < end else k[-1][1])], 'lin')


def b_p4_brethren():
    """BossState.P4_BRETHREN (boss/GuardianScene turns him; scene 6 of docs/FIGHT_CUTSCENES_HANDOFF.md). His hand still on the scar from "la luna knows it too"; round to
    his own; a hand out to one side of them, and to the other ("My brothers... my sisters"); it comes home to his heart; and on "I cannot win it alone" his head goes down, and
    his arms with it. Up again, slowly, on "Tonight"; and then it is thrown out of him: one arm ("your hearts"), both ("your SOULS"), and up at the moon with everything he has
    ("your STRENGTH"), shaking, until it answers."""
    call, sis, people, alone, ask, hearts, yours, strong, turn, end = (beat('p4.' + n, 0) for n in ('call', 'sisters', 'people', 'alone', 'ask', 'hearts', 'yours', 'strength', 'turn', 'brethren_end'))
    a = B('p4_brethren', end, 'hold')
    a.scale('blood', [(0, SHOWN), (end, SHOWN)], 'lin')
    A, HEART, OUT = Arms(a), ((SCAR_R, 1.3, 5.6)), ([-40, 0, 74], 1.5, 0)
    A.at(0, HEART, ([-10, 0, -20], 1, 0)).at(call - .3, HEART, A.m(A.REST)).at(call + .5, OUT, A.m(A.REST)).at(sis - .15, OUT, A.m(A.REST)).at(sis + .5, OUT, A.m(OUT)).both(people - .4, OUT)
    A.at(people + .5, HEART, A.m(A.REST)).at(alone - .1, HEART, A.m(A.REST)).both(alone + 1.1, ([4, 0, 10], 1, 0)).both(ask - .1, ([4, 0, 10], 1, 0)).both(ask + 1.6, A.LOW)
    # thrown: there in three ticks, and past it
    A.both(hearts - .12, ([-10, 0, 40], 1, 0)).at(hearts + .14, A.WIDER, A.m(A.LOW), OUTQ).at(hearts + .5, A.WIDE, A.m(A.LOW)).at(yours - .2, A.OPEN, A.m(A.LOW))
    A.both(yours + .14, ([-34, 0, 122], 1.9, 0), OUTQ).both(yours + .6, A.WIDE).both(strong - .22, ([-30, 0, 60], 1.0, 0)).both(strong + .2, A.SKY, OUTQ)
    n = max(1, int((turn - strong - .3) / .1))
    for q in range(n):
        A.both(strong + .3 + .1 * q, ([-14, 0, 150 + (3 if q % 2 else -2)], 1.9, 0))
    A.both(turn + .6, A.SKY).both(turn + 1.7, A.LOW)
    A.done(end)
    a.rot('torso', [(0, [-22, 0, 3]), (.5, [-6, 0, 0], IO), (call, [4, 0, 0], IO), (call + .8, [2, 0, 5], IO), (sis + .6, [2, 0, -5], IO), (people - .2, [2, 0, 0], IO), (people + .7, [9, 0, 2], IO), (alone, [11, 0, 2]),
                    (alone + 1.2, [30, 0, 0], IO), (ask - .3, [31, 0, 0]), (ask + 1.7, [2, 0, 0], IO), (hearts - .1, [12, 0, 0], IO), (hearts + .14, [-10, 0, 7], OUTQ), (hearts + .6, [-5, 0, 5], IO), (yours - .14, [14, 0, 0], IO),
                    (yours + .16, [-15, 0, 0], OUTQ), (yours + .7, [-9, 0, 0], IO), (strong - .2, [21, 0, 0], IO), (strong + .2, [-20, 0, 0], OUTQ), (strong + .7, [-17, 0, 0], IO), (turn + .5, [-18, 0, 0]),
                    (turn + 1.8, [-3, 0, 0], IO), (end, [-2, 0, 0])], 'lin')
    # his chest: a breath before every one of them, and it goes into it
    puff = [(0, [1, 1, 1]), (call - .1, [1.02, 1.03, 1.03], IO), (sis, [1, 1, 1], IO), (people - .1, [1.03, 1.04, 1.04], IO), (alone, [1, .99, 1], IO), (alone + 1.3, [.98, .96, .98], IO), (ask - .15, [1.04, 1.05, 1.05], IO), (ask + 1.8, [1, 1, 1], IO)]
    for at, big in ((hearts, .05), (yours, .07), (strong, .09)):
        puff += [(at - .08, [1 + big, 1 + big, 1 + big], IO), (at + .14, [1 - big * .6, 1 + big * .9, 1 - big * .6], OUTQ), (at + .5, [1, 1, 1], IO)]
    a.scale('body', puff + [(turn + 1.4, [1.04, 1.05, 1.05], IO), (end, [1, 1, 1], IO)], 'lin')
    for leg, g in (('leg_r', 1), ('leg_l', -1)):
        a.rot(leg, [(0, [0, 0, 4 * g]), (yours - .1, [0, 0, 4 * g]), (yours + .16, [0, 0, 11 * g], OUTQ), (end, [0, 0, 11 * g])], 'lin')
    still_brows(a)
    return a


def b_p4_souls():
    """BossState.P4_SOULS (GuardianScene lifts him, and takes him to his band). Arms out, low, waiting; theirs hit him, one after another and then all at once, and lift him, his
    head back; on his way over to the stage it is done. Before the singer he is still. He nods back (p4.nod2), slowly; the last one lands (p4.last) and it is the one that
    rocks him; a hand flat on where it went in; his eyes shut; and he looks up."""
    band, face, nod, last, shut, zoom, end = (beat('p4.' + n, 0) for n in ('band', 'singer', 'nod2', 'last', 'shut', 'zoom', 'souls_end'))
    hits = round(last + 1.0, 2)
    a = B('p4_souls', end, 'hold')
    a.scale('blood', [(0, SHOWN), (end, SHOWN)], 'lin')
    A = Arms(a)
    A.both(0, A.LOW).both(2.6, A.LOW).both(4.4, A.OPEN).both(6.2, A.WIDE).both(8.0, A.WIDER).both(band - .4, A.WIDER).both(band + 3, A.WIDE).both(face - 1.4, A.REST).both(hits, A.REST)
    A.at(hits + .16, ([-40, 0, 62], 1, 0), A.m(([-40, 0, 62], 1, 0)), OUTQ).at(hits + .75, (SCAR_R, 1.3, 5.6), A.m(A.REST)).at(end, (SCAR_R, 1.3, 5.6), A.m(A.REST))
    A.done(end)
    rock = [(0, [-2, 0, 0]), (2.8, [3, 0, 0], IO)]
    # they do not go in gently: one, and another, and then one on top of the other, harder and harder, to the last of the stands (GuardianScene.STANDS_END)
    blows, t = [], 4.4
    while t < band - 4.0: blows.append(round(t, 2)); t += max(.21, .5 - .016 * len(blows))
    for i, t in enumerate(blows):
        g = i / len(blows)
        rock += [(t, [6 - 7 * g, 0, 0], IO), (round(t + .08, 2), [-5 - 9 * g, 0, (3 + 3 * g) * (1 if i % 2 else -1)], OUTQ)]
    a.rot('torso', rock + [(band - .2, [-11, 0, 0], IO), (band + 3, [-9, 0, 0], IO), (face - 1.6, [2, 0, 0], IO), (nod - .15, [2, 0, 0]), (nod + .5, [19, 0, 0], IO), (nod + .85, [19, 0, 0]), (nod + 1.5, [2, 0, 0], IO),
                           (hits - .04, [2, 0, 0]), (hits + .12, [-17, 0, 0], OUTQ), (hits + .8, [9, 0, 2], IO), (zoom - .1, [11, 0, 1]), (zoom + .4, [0, 0, 0], IO), (end, [0, 0, 0])], 'lin')
    k = [(0, [1, 1, 1])]
    for i, t in enumerate(blows):
        g = .05 * i / len(blows)
        k += [(t, [1 + .8 * g] * 3, IO), (round(t + .08, 2), [1.03 + g, 1.05 + g, 1.03 + g], OUTQ)]
    a.scale('body', k + [(band + .4, [1.04, 1.05, 1.04], IO), (face - 1, [1, 1, 1], IO), (hits - .04, [1, 1, 1]), (hits + .12, [1.09, 1.07, 1.09], OUTQ), (hits + .8, [1.02, 1.02, 1.02], IO), (end, [1.02, 1.02, 1.02])], 'lin')
    hover(a, .3, end + 9, end)
    still_brows(a)
    return a


def b_p4_halfbaked():
    """BossState.P4_HALFBAKED. In the dark, on his feet, his arms a little off his sides: nobody sees him, but what comes to him goes round him. On one frame (p4.flash) all of it,
    and he is down on one knee in the middle of it, a fist in the sand, his head bowed. His back rises (p4.wings: form controller: they open), a breath; up (p4.rises), slowly, to
    the whole height of him; his fists on his hips; and his head comes down to us, a little over to one side (p4.smirk6)."""
    flash, wings, up, smirk, end = (beat('p4.' + n, 0) for n in ('flash', 'wings', 'rises', 'smirk6', 'halfbaked_end'))
    a = B('p4_halfbaked', end, 'hold')
    HANG, KNEE, FIST = ([-6, 0, 24], 1, 0), ([-40, -10, 10], 1.05, 0), ([-30, 4, -8], 1.35, 0)
    A = Arms(a)
    A.both(0, HANG).both(flash - .02, HANG).at(flash, KNEE, FIST).at(wings - .1, KNEE, FIST).at(wings + .9, ([-34, -6, 16], 1.05, 0), ([-26, 4, -14], 1.35, 0)).at(up, ([-34, -6, 16], 1.05, 0), ([-26, 4, -14], 1.35, 0))
    A.both(up + 1.3, ([-6, 0, 34], 1, 0)).both(up + 1.9, A.LOW).both(smirk - .5, A.HIP).both(end, A.HIP)
    A.done(end)
    a.rot('torso', [(0, [0, 0, 0]), (flash - .02, [0, 0, 0]), (flash, [30, 0, 0]), (flash + 2, [28, 0, 0], IO), (flash + 4, [30, 0, 0], IO), (wings - .1, [31, 0, 0], IO), (wings + .5, [17, 0, 0], IO), (wings + 1.6, [20, 0, 0], IO),
                    (up, [22, 0, 0], IO), (up + .9, [15, 0, 0], IO), (up + 1.9, [-9, 0, 0], IO), (smirk - .7, [-10, 0, 0]), (smirk + .15, [6, 0, -6], IO), (end, [6, 0, -6])], 'lin')
    a.pos('root', [(0, [0, 0, 0]), (flash - .02, [0, 0, 0]), (flash, [0, -4.2, 0]), (up, [0, -4.2, 0]), (up + .35, [0, -4.7, 0], IO), (up + 1.5, [0, .3, 0], IO), (up + 1.9, [0, 0, 0], IO), (end, [0, 0, 0])], 'lin')
    a.scale('body', [(0, [1, 1, 1]), (flash - .02, [1, 1, 1]), (flash, [1.03, 1.03, 1.03])] + [(round(flash + 1.3 * q, 2), [1.03 + (.02 if q % 2 else 0)] * 3, IO) for q in range(1, int((up - flash) / 1.3))]
            + [(up + 1.9, [1.06, 1.06, 1.06], IO), (smirk, [1.03, 1.03, 1.03], IO), (end, [1.03, 1.03, 1.03])], 'lin')
    for leg, g in (('leg_r', 1), ('leg_l', -1)):
        down = [-80 if g > 0 else 70, 0, 6 * g]
        a.rot(leg, [(0, [0, 0, 5 * g]), (flash - .02, [0, 0, 5 * g]), (flash, down), (up + .3, down), (up + 1.5, [0, 0, 6 * g], IO), (end, [0, 0, 6 * g])], 'lin')
    still_brows(a)
    return a


BOW_UP = [-138, 0, -12]          # the bow arm up at the moon (left)
NOCK_R = [-124, -54, 2]          # the right hand at the bow, nocking
DRAW_R = [-136, 30, 44]          # drawn back to his cheek
# the same in scene 6, for Arms: his left, up at the moon and straight; the right out to the string, and all the way back to his cheek, under his eye (the string and what is on it are
# light, from the tips of the bow to that fist: client/GuardianFx.bow)
# (2026-12-24, the user: "when he pulls the bow, he does it sideways": both hands and what is on the string are on one line, which goes to the moon: he stands across it as an archer does
# (GuardianScene.yaw), and the bow stands up in his fist, its back to where it is going)
AIM, DRAWN = ([-125.2, 14.0, -8.7], 2.2, 6), ([-49.6, -6.5, 24.3], .889, 0)
# (nocked low, under his mouth: up at his face the hand goes over all of it; and up, and back, in one)
LOW_BOW, NOCK = ([-74.6, 19.5, 9.5], 2.2, 6), ([-55.6, -27.9, -33.1], 2.017, 7)
BOW_NOCKED, BOW_DRAWN = [-15.0, 1.8, -35.7], [-5.6, 40.0, -64.6]


def bow_shot(a, t0, draw, loose):
    """The right hand: to the bow (nock), the draw, the loose; the drawn string and the arrow shown between."""
    a.vis('bow_drawn', False, [(draw, True), (loose, False)])
    a.vis('aztec_arrow', False, [(round(t0 + 0.15, 2), True), (loose, False)])


def b_p4_bow():
    """BossState.P4_BOW. He puts his left hand out and there is a bow in it (0.4: GuardianScene.BOW_FORM); up at the moon; the string to his shoulder, slowly, all of him behind it; gone
    (3.3: BOW_LOOSE), and he stays as he was and watches it get there. It opens its mouth (p4.jaw6 .. p4.gape): the bow goes down, and he leans back to look at it, and his arms come away
    from his sides to it, by themselves."""
    jaw, gape, inside, end = beat('p4.jaw6', 104), beat('p4.gape', 182), beat('p4.inside', 196), beat('p4.bow_end', 246)
    a = B('p4_bow', end, 'hold')
    nock, draw, loose = 1.4, 1.75, 3.3
    A = Arms(a)
    A.at(0, A.REST, A.m(A.HIP)).at(.4, None, ([-70, 0, -16], 1.3, 4)).at(.75, A.REST, ([-74, 0, -14], 1.35, 4)).at(1.3, None, LOW_BOW).at(nock, NOCK).at(draw, NOCK, LOW_BOW)
    A.at(2.4, None, AIM).at(2.75, DRAWN).at(loose - .06, DRAWN).at(loose + .1, ([-24, 0, 108], 1.5, 0), None, OUTQ).at(loose + .7, ([-24, 0, 100], 1.4, 0), AIM)
    a.rot('aztec_bow', [(0, BOW_NOCKED), (draw, BOW_NOCKED), (2.5, BOW_DRAWN, IO), (loose + .7, BOW_DRAWN), (jaw + 1.2, [0, 0, 0], IO), (end, [0, 0, 0])], 'lin')
    A.at(jaw - .2, A.REST, AIM).at(jaw + 1.5, A.REST, A.m(A.LOW)).at(inside - .2, A.REST, A.m(A.LOW)).both(end, ([-24, 0, 74], 1.3, 0))
    A.done(end)
    a.rot('torso', [(0, [-5, 0, 0]), (.75, [-2, 0, 0], IO), (1.4, [-4, 0, 0], IO), (draw, [-4, 0, 0]), (2.5, [-14, 0, 0], IO), (loose - .06, [-15, 0, 0], IO), (loose + .12, [-9, 0, 0], OUTQ), (loose + .8, [-14, 0, 0], IO), (jaw + .1, [-14, 0, 0]),
                    (jaw + 1.4, [-10, 0, 0], IO), (gape, [-19, 0, 0], IO), (inside, [-19, 0, 0]), (end, [-22, 0, 0], IO)], 'lin')
    for leg, g in (('leg_r', 1), ('leg_l', -1)):
        a.rot(leg, [(0, [0, 0, 6 * g]), (.9, [0, 0, 6 * g]), (1.4, [0, 0, 13 * g], IO), (loose + .9, [0, 0, 13 * g]), (jaw + .1, [0, 0, 6 * g], IO), (end, [0, 0, 6 * g])], 'lin')
    breathing(a, end)
    still_brows(a)
    return a


def b_p4_watch():
    """BossState.P4_SERPENTS. One hand to the sky, on the first of their names (p4.quetzal); the other on the second (p4.kukul); both arms open under them as they go over and round. Then he
    crooks a finger at the two of them ("Come down..."), and it comes down until it is pointing at you ("...the one who wants MY throne!"); and his arms go wide and he lets them come."""
    q, o, k, over, around, meet, plunge, end = (beat('p4.quetzal', 6), beat('p4.out1', 92), beat('p4.kukul', 86), beat('p4.over', 152), beat('p4.around', 230), beat('p4.meet', 304), beat('p4.plunge', 376), beat('p4.serpents_end', 422))
    a = B('p4_watch', end, 'hold')
    A = Arms(a)
    OPEN = ([-24, 0, 74], 1.3, 0)
    A.both(0, OPEN).at(q - .02, ([-40, 0, 40], 1.1, 0), A.m(OPEN)).at(q + .32, A.SKY, A.m(A.LOW), OUTQ).at(q + 1.6, A.SKY, A.m(A.LOW)).at(q + 2.4, A.WIDE, A.m(A.LOW)).at(o, A.WIDE, A.m(A.LOW)).at(o + 2.3, A.WIDER, A.m(A.WIDE)).at(o + 3.2, A.WIDER, A.m(A.WIDE))
    A.at(k - .3, A.WIDE, ([-40, 0, -40], 1.1, 0)).at(k + .1, A.WIDE, A.m(A.SKY), OUTQ).at(k + 1.6, A.WIDE, A.m(A.SKY)).both(over + .2, A.WIDER).both(around + 1.6, A.WIDER).both(meet - .5, A.LOW)
    A.at(meet, A.SKY, None).at(meet + .35, ([-40, 0, 128], 1.3, 0)).at(meet + .7, A.SKY).at(meet + 1.05, ([-52, 0, 112], 1.35, 2)).at(meet + 1.2, ([-52, 0, 112], 1.35, 2)).at(meet + 1.6, A.FINGER, None).at(plunge - .3, A.FINGER, A.m(A.LOW)).both(plunge + .3, A.WIDER)
    A.done(end)
    a.rot('torso', [(0, [-22, 0, 0]), (q, [-12, 0, 0], IO), (q + .35, [-25, 0, -4], OUTQ), (q + 1.6, [-23, 0, -3]), (o, [-18, 0, 0], IO), (o + 3.2, [-25, 0, 0], IO), (k - .3, [-15, 0, 0], IO), (k + .12, [-25, 0, 4], OUTQ), (k + 1.8, [-22, 0, 3]), (over + .3, [-27, 6, 0], IO), (around, [-24, -6, 0], IO),
                    (around + 2.2, [-22, 0, 0], IO), (meet - .4, [-8, 0, 0], IO), (meet + .4, [-14, 0, -3], IO), (meet + 1.0, [-9, 0, -2], IO), (meet + 1.5, [5, -3, 0], IO), (meet + 1.7, [3, -3, 0], IO), (meet + 1.9, [10, -2, 0], OUTQ), (plunge - .15, [5, -2, 0]), (plunge + .4, [-24, 0, 0], IO), (end, [-16, 0, 0], IO)], 'lin')
    for leg, g in (('leg_r', 1), ('leg_l', -1)):
        a.rot(leg, [(0, [0, 0, 6 * g])], 'lin')
    breathing(a, end)
    still_brows(a)
    return a


def b_p4_talking():
    """BossState.P4_TALKING. "NOW...": a fist, shaken at the two of them as they cross; "we're..."; "TALKING!!!" (1.9 s into it), and both of them go up, and he is off the ground."""
    line, end = beat('p4.talking', 6), beat('p4.talking_end', 54)
    a = B('p4_talking', end, 'hold')
    A = Arms(a)
    big = line + 1.9
    FIST, UP = ([-60, 0, 58], 1.35, 3), ([-16, 0, 146], 1.85, 0)
    A.at(0, A.HIP, ([-14, 0, -24], 1, 0)).at(line - .12, ([-20, 0, 30], .95, 1)).at(line + .12, FIST, A.m(A.HIP), OUTQ).at(line + .5, FIST).at(line + .95, ([-52, 0, 48], 1.2, 3)).at(line + 1.1, FIST, None, OUTQ).at(big - .5, FIST, A.m(A.HIP))
    A.both(big - .12, ([-36, 0, 30], 1.0, 2)).both(big + .14, UP, OUTQ).both(big + .45, ([-16, 0, 138], 1.6, 0)).both(big + .65, UP, OUTQ)
    A.done(end)
    a.rot('torso', [(0, [-16, 0, 0]), (line - .12, [2, 0, 0], IO), (line + .12, [-8, 0, 3], OUTQ), (line + .95, [-5, 0, 3], IO), (line + 1.1, [-9, 0, 3], OUTQ), (big - .12, [9, 0, 0], IO), (big + .14, [-19, 0, 0], OUTQ), (big + .65, [-21, 0, 0], IO), (end, [-17, 0, 0], IO)], 'lin')
    for leg, g in (('leg_r', 1), ('leg_l', -1)):
        a.rot(leg, [(0, [0, 0, 6 * g]), (big, [0, 0, 6 * g]), (big + .16, [10, 0, 14 * g], OUTQ), (big + .5, [0, 0, 8 * g], IO)], 'lin')
    a.pos('root', [(0, [0, 0, 0]), (big - .12, [0, -1.2, 0], IO), (big + .16, [0, 3.2, 0], OUTQ), (big + .42, [0, 0, 0], 'easeInQuad'), (big + .52, [0, -.7, 0], IO), (big + .7, [0, 0, 0], IO), (end, [0, 0, 0])], 'lin')
    still_brows(a)
    return a


def swings(A, go, stop, wide=20):
    """His arms with his legs, over a walk."""
    n = int((stop - go) / .65 + 1e-6)
    for i in range(n):
        k = 9 if i % 2 else -9
        A.at(go + .3 + .65 * i, ([-10 + k, 0, wide], 1, 0), ([-10 - k, 0, -wide], 1, 0))


def b_p4_walk():
    """BossState.P4_TOBAND (GuardianScene walks him, from p4.comes). Over to them, through the middle of it; there is no hurry in it, and nothing in his hands."""
    go, end = beat('p4.comes', 201), beat('p4.toband_end', 289)
    a = B('p4_walk', end, 'hold')
    A = Arms(a)
    A.both(0, A.REST).both(go, A.REST)
    swings(A, go, end - .2)
    A.both(end, A.REST)
    A.done(end)
    a.rot('torso', [(0, [0, 0, 0]), (go, [0, 0, 0])] + [(round(go + .3 + .65 * i, 2), [3, 3 if i % 2 == 0 else -3, 0], IO) for i in range(int((end - go - .4) / .65))] + [(end, [0, 0, 0], IO)], 'lin')
    stroll(a, ((go, end - .2),), end)
    still_brows(a)
    return a


def b_p4_honor():
    """BossState.P4_HONOR. His hand on his heart, his head down a moment to them (p4.honor: "Señores... it has been an honor."); the hand opened to them on "one last song"; back on
    his heart while they say goodbye to one another, and he waits, and it is a long time; the nod back to the one who leads them (p4.nod); and they strike up (p4.song): his arms open
    to it, his head going with it."""
    line, been, need, fa, nod, song, end = beat('p4.honor', 10), beat('p4.been', 35), beat('p4.need', 111), beat('p4.farewell_a', 133), beat('p4.nod', 613), beat('p4.song', 715), beat('p4.honor_end', 772)
    a = B('p4_honor', end, 'hold')
    A = Arms(a)
    ON, HIS = ([-54, -44, 6], 1.2, 5.6), ([-10, 0, -20], 1, 0)
    A.at(0, A.REST, HIS).at(line - .1, ON).at(need + .7, ON).at(need + 1.4, ([-74, 4, 22], 1.5, 4)).at(fa - .5, ([-74, 4, 22], 1.5, 4)).at(fa + .4, ON).at(song - .1, ON, HIS)
    A.at(song + .5, A.WIDE, A.m(A.WIDE), OUTQ)
    A.done(end)
    groove = [(round(song + .9 + .47 * i, 2), [4 if i % 2 else -8, 0, 0], IO) for i in range(int((end - song - .95) / .47))]
    a.rot('torso', [(0, [0, 0, 0]), (line - .1, [4, 0, 0], IO), (been, [6, 0, 0], IO), (been + .6, [15, 0, 0], IO), (been + 2.0, [15, 0, 0]), (need - .3, [4, 0, 2], IO), (need + 1.4, [7, 0, 0], IO), (fa - .5, [6, 0, 0]), (fa + .5, [3, 0, 0], IO), (nod + .55, [3, 0, 0]),
                    (nod + .95, [12, 0, 0], IO), (nod + 1.2, [12, 0, 0]), (nod + 1.8, [2, 0, 0], IO), (song - .1, [2, 0, 0]), (song + .4, [-10, 0, 0], OUTQ)] + groove + [(end, [-4, 0, 0], IO)], 'lin')
    for leg, g in (('leg_r', 1), ('leg_l', -1)):
        a.rot(leg, [(0, [0, 0, 4 * g])], 'lin')
    breathing(a, end)
    still_brows(a)
    return a


def b_p4_muchachas():
    """BossState.P4_MUCHACHAS (GuardianScene has where he is, and she; tools/duo.py where their hands are; hers: tools/gen_salsa.py duet). Round to the sand, arms open: "Hey! Where are my
    muchachas?"; two claps, on the beat (p4.clap, p4.rise), and up they come on either side of him, and he goes out between them, a hand to these, a hand to those; to the very middle; and
    holds one down to the floor, and she comes up with hers in it (p4.her). Side by side, out to the house, hips and feet, six beats of it (p4.step); round she goes before him under his arm, from
    the one hand to the other ("Ha ha! I still got it!"); in under it, and he says it to you with his arm round her ("This was never a fight, amigo."); out along it and back in ("It is a DANCE.");
    down over his arm ("Keep up with me..."); and he opens his hand ("...or fall")."""
    import duo
    b = lambda k: beat('p4.' + k, 0)
    line, clap, rise, half, mid, her, step, twirl, holds, never, dip, falls, end = (b(k) for k in ('muchachas', 'clap', 'rise', 'half', 'middle', 'her', 'step', 'twirl', 'holds', 'lead', 'dip', 'falls', 'muchachas_end'))
    a = B('p4_muchachas', end, 'hold')
    A = Arms(a)
    APART, HIT = ([-84, 14, 14], 1.55, 5), ([-84, -25, 4], 1.55, 5)
    A.both(0, A.WIDE).both(line + .5, A.WIDE).both(line + 1.0, A.OPEN).both(clap - .5, A.OPEN).both(clap - .12, APART).both(clap, HIT, INQ).both(clap + .2, APART, OUTQ).both(rise - .06, APART).both(rise, HIT, INQ).both(rise + .1, HIT)
    SHOW, PROUD = ([-34, 0, 86], 1.5, 0), ([-24, 0, 128], 1.45, 0)
    A.at(rise + .7, SHOW, A.m(A.REST)).at(rise + 1.7, SHOW, A.m(A.REST)).at(half + .1, A.REST, A.m(SHOW)).at(half + 1.1, A.REST, A.m(SHOW)).at(half + 1.8, A.OPEN, A.m(A.OPEN)).at(mid - .45, A.OPEN, A.m(A.OPEN))

    def hold(t, side, at, ease=IO, lean=(0, 0, 0), ahead=4):
        n = 'arm_' + side
        r, k, _ = duo.reach(side, duo.place(t, b, True, *at), ahead, most=2.5, lean=lean)
        A.k[n].append((round(t, 3), (duo.near(r, A.k[n][-1][1][0]), k, ahead), ease))
    # down for hers
    hold(mid + .1, 'l', (1.6, .75, .9)), hold(her + .35, 'l', (1.6, .7, .9))
    A.at(mid + .1, A.HIP).at(step - .5, A.HIP)
    for t, at, e in duo.joined(b):
        hold(t, 'l', at, e)
    # his own on every other beat: out, and back to his hip
    n = int((twirl - step) / duo.BEAT)
    for i in range(n - 1):
        A.at(step + (i + .5) * duo.BEAT, PROUD if i % 2 else A.HIP, None, OUTQ)
    # she goes round under his left, and is before him, and it is his right she is under
    over = lambda t: (duo.hers(t, b)[0] * .8, 2.75, duo.hers(t, b)[1] * .8 + .15)
    swap = (twirl + holds) / 2
    A.at(twirl - .1, A.HIP).at(swap - .45, A.HIP)
    ts = [twirl + .15 + i * .2 for i in range(20)]
    for t in ts:
        if t < swap + .1:
            hold(t, 'l', over(t), ahead=5)
        if swap - .05 <= t < holds - .25:
            hold(t, 'r', [over(t)[0] - .45, 2.7, over(t)[2] + .2], ahead=6)
    A.at(swap + .55, None, A.m(PROUD), OUTQ).at(holds - .3, None, A.m(PROUD)).at(holds + .25, None, A.m(A.HIP))
    behind = (-2.35, 1.15, -.85)
    hold(holds, 'r', behind, ahead=-5)
    # to you; and that is what it is
    A.at(never + .2, None, A.m(A.HIP)).at(never + .7, None, A.m(A.OPEN)).at(never + 2.1, None, A.m(A.OPEN)).at(never + 2.42, None, A.m(A.HIP))
    hold(never + 2.42, 'r', behind, ahead=-5)
    out = lambda t: (duo.hers(t, b)[0] * .58, 1.6, .35)
    hold(never + 2.92, 'r', out(never + 2.92), OUTQ, ahead=2), hold(never + 3.15, 'r', out(never + 3.15), ahead=2)
    A.at(never + 2.88, None, A.m(PROUD), OUTQ).at(never + 3.2, None, A.m(PROUD))
    down = (7, 0, -15)
    hold(dip - .15, 'r', (-2.4, 1.2, -.6), ahead=-3), hold(dip + .15, 'r', (-2.75, 1.0, -.45), OUTQ, down, -3), hold(falls - .02, 'r', (-2.75, .95, -.45), IO, down, -3)
    A.at(dip + .15, None, A.m(SHOW), OUTQ).at(falls - .02, None, A.m(SHOW))
    A.at(falls + .2, ([-40, 0, 78], 1.4, 2), A.m(A.HIP), OUTQ).at(falls + .75, ([-40, 0, 74], 1.4, 2), A.m(A.HIP)).both(end, A.LOW)
    A.done(end)
    on = lambda i, x, y, z: [x, y if i % 2 else -y, z if i % 2 else -z]
    rock = [(round(step + (i + .5) * duo.BEAT, 3), on(i, -3, 7, 10), IO) for i in range(n - 1)]
    laugh = [(round(twirl + .35 + i * .16, 3), [-12 if i % 2 else -6, 0, 3], IO) for i in range(4, 12)]
    sway = [(round(holds + .1 + i * duo.BEAT, 3), on(i, -2, 0, 4), IO) for i in range(1, int((never + 2.4 - holds) / duo.BEAT))]
    strut = [(round(rise + .3 + .65 * i, 2), [-4, 5 if i % 2 else -5, 4 if i % 2 else -4], IO) for i in range(int((mid - rise - .4) / .65))]
    a.rot('torso', [(0, [-6, 0, 0]), (line + .3, [-9, 0, 0]), (line + 1.0, [-2, 22, 0], IO), (line + 1.5, [-2, 22, 0]), (line + 2.1, [-2, -22, 0], IO), (clap - .4, [-2, -20, 0]), (clap - .1, [0, 0, 0], IO), (rise + .1, [2, 0, 0])] + strut
          + [(mid + .15, [9, 0, 8], IO), (her + .3, [10, 0, 9]), (her + 1.2, [-5, 0, -3], IO)] + rock + [(twirl + .05, [0, 0, 0], IO), (twirl + .6, [-7, 0, 5], IO)] + laugh + [(holds - .35, [-5, 0, -5], IO), (holds, [0, 0, 3], IO)] + sway
          + [(never + 2.45, [2, 0, 3], IO), (never + 2.9, [-7, 0, 9], OUTQ), (never + 3.15, [-6, 0, 9]), (dip - .15, [0, 0, -3], IO), (dip + .15, down, OUTQ), (falls, [9, 0, -17], IO), (falls + .45, [2, 0, 0], IO), (end, [-3, 0, 0], IO)], 'lin')
    legs, low = stroll(a, ((rise - .1, half + .1), (half + .15, mid - .1)), end, keep=False)
    # out with the one and in with it, out with the other: the way the two of them are going
    for i in range(n):
        t = step + (i + .5) * duo.BEAT
        g = 1 if i % 4 < 2 else -1
        legs[g].append((t, [-10, 0, 15 * g], OUTQ)), legs[g].append((t + duo.BEAT * .5, [0, 0, 3 * g], IO))
        legs[-g].append((t, [6, 0, 2 * -g], IO)), legs[-g].append((t + duo.BEAT * .5, [0, 0, 5 * -g], IO))
        low += [(t - duo.BEAT * .5, [0, -.4, 0], IO), (t, [0, .9, 0], OUTQ)]
    for i in range(1, int((never + 2.4 - holds) / duo.BEAT)):
        t = holds + .1 + i * duo.BEAT
        for g in (1, -1):
            legs[g].append((t, [(-9 if (i % 2 == 0) == (g > 0) else 5), 0, 4 * g], IO))
        low += [(t - duo.BEAT * .5, [0, -.3, 0], IO), (t, [0, .4, 0], IO)]
    for g in (1, -1):
        legs[g] += [(never + 2.55, [0, 0, 4 * g], IO), (never + 2.9, [(0 if g > 0 else -12), 0, (6 if g > 0 else -20)], OUTQ), (never + 3.15, [(0 if g > 0 else -12), 0, (6 if g > 0 else -20)]),
                    (dip - .3, [0, 0, 4 * g], IO), (dip + .1, [(-16 if g > 0 else 8), 0, 10 * g], OUTQ), (falls, [(-16 if g > 0 else 8), 0, 10 * g]), (falls + .5, [0, 0, 4 * g], IO)]
    low += [(never + 2.58, [0, 0, 0], IO), (never + 2.9, [0, 1.0, 0], OUTQ), (never + 3.05, [0, 0, 0], INQ), (dip - .3, [0, 0, 0], IO), (dip + .1, [0, -1.2, 0], OUTQ), (falls, [0, -1.2, 0]), (falls + .5, [0, 0, 0], IO)]
    settle_legs(a, legs, low, end)
    still_brows(a)
    a.sound(round(clap, 2), 'clap').sound(round(rise, 2), 'clap')
    return a


# ------------------------------------------------------------------ scene 7, his death (boss/DeathScene): there are no legs under him

class Stump(Arms):
    """What is left of him: his body sits on the sand however he leans, and an arm that would go through it lies along it instead. Leans: (t, back or forward, over, off the
    ground px, ease); minus is on his back."""

    def __init__(self, a):
        super().__init__(a)
        self.leans, self.breaths = [], []

    def breathe(self, t0, t1, deep=1.2, every=3.4):
        """All of him, back and forward with it; slower at the end, and less."""
        self.breaths.append((t0, t1, deep, every))
        return self

    def lean(self, t, x, z=0, up=0, ease=IO):
        self.leans.append((round(t, 3), np.array([x, z, up], float), ease))
        return self

    @staticmethod
    def on(ks, t):
        import anim_preview as AP
        if t <= ks[0][0]:
            return ks[0][1]
        for p, q in zip(ks, ks[1:]):
            if t <= q[0]:
                return p[1] + (q[1] - p[1]) * AP.ease(q[2], (t - p[0]) / max(1e-6, q[0] - p[0]), None)
        return ks[-1][1]

    def done(self, end, legs=0):
        import fight_body as FB
        box = np.array([[x, y, z] for x in (-8, 8) for y in (4, 24) for z in (-8, 8)], float)
        T = sorted({round(i * .1, 2) for i in range(int(end * 10) + 1)} | {round(t, 2) for t, *_ in self.leans} | {round(end, 2)})
        flat = {n: [(t, np.array([*v[0], v[1], v[2]], float), e) for t, v, e in ks] for n, ks in self.k.items()}
        rot, pos, arm = [], [], {n: ([], [], []) for n in flat}
        for t in T:
            x, z, up = self.on(self.leans, t)
            for t0, t1, deep, every in self.breaths:
                if t0 < t < t1:
                    q = (t - t0) / (t1 - t0)
                    x += deep * min(1, (t - t0) / .8, (t1 - t) / .8) * (1 - .35 * q) * math.sin(2 * math.pi * (t - t0) / every * (1 - .12 * q))
                    z += .35 * deep * min(1, (t - t0) / .8, (t1 - t) / .8) * math.sin(2 * math.pi * (t - t0) / (every * 2.3))
            R = FB.turn([x, 0, z])
            y = up - (box @ R.T)[:, 1].min() if t >= legs else up
            rot.append((t, [round(x, 2), 0, round(z, 2)]))
            # (about his own middle: he leans where he is)
            pos.append((t, [0, round(y, 2), round(12 * math.sin(math.radians(x)), 2)]))
            for n, ks in flat.items():
                rx, ry, rz, k, fw = self.on(ks, t)
                k, fw = min(k, 1.12), min(fw, 3)                       # (the user: "you stretch his arm when he reaches for the sky, you shouldnt do that")
                g = 1 if n == 'arm_r' else -1
                far = np.array([[g * dx, dy, dz] for dx in (-5, 0) for dy in (2, -9.5 - (k - 1) * ARM_REACH) for dz in (-3.4, 3.4)])
                for _ in range(80):
                    low = ((far @ FB.turn([rx, ry, rz]).T + [-8 * g, 11, -fw]) @ R.T)[:, 1].min() + y
                    if low >= .05 or t < legs:
                        break
                    rz += 1.5 * g
                for out, v in zip(arm[n], ([round(rx, 1), round(ry, 1), round(rz, 1)], [0, 0, round(-fw, 2)], round(k, 3))):
                    out.append((t, v))
        a = self.a
        a.rot('root', rot, 'lin').pos('root', pos, 'lin')
        for n, (r, p, k) in arm.items():
            a.rot(n, r, 'lin').pos(n, p, 'lin')
            stretch(a, n, k)


# held up in his singer's arms (scene 7): both arms hanging as they are left
HUNG, HUNG_L = ([-10, 0, 26], 1.0, 0), ([-6, 0, -20], 1.0, 0)

# sat on the sand: a hand on it behind him; flat on the scar; held out to somebody; up to somebody; open beside him
PROP, HOLDS_SCAR = ([34, 0, 30], 1.15, 0), ([-34, -46, 4], 1.15, 5.6)          # (under his mouth, never over it)
LIES = ([-22, 0, 36], 1.1, 0)      # beside him, the back of it on the sand
GIVES, ASKS, BESIDE = ([-66, 0, 12], 1.35, 4), ([-104, 0, 16], 1.6, 4), ([-24, 0, 50], 1.1, 0)


def no_legs(a, t0=0):
    for leg in ('leg_r', 'leg_l'):
        a.scale(leg, [(0, [1, 1, 1]), (round(t0 - .01, 2), [1, 1, 1]), (t0, [0, 0, 0])] if t0 else [(0, [0, 0, 0])], 'lin')


def dying(name, end):
    a = B(name, end, 'hold')
    a.scale('blood', [(0, SHOWN), (end, SHOWN)], 'lin')
    return a


@clean()
def b_p5_fall():
    """BossState.P5_FALL. The last blow: off his feet, over, and flat on his back, his head to the throne (end.land), as he goes down in every other fight; the slide. He lies there. The
    arm he lifts over himself to look at has no hand on it (end.lift, end.knows); it falls. The throne, over his own head (end.look). He gets over onto his front, and it takes him two
    goes (end.roll); there he is turned the other way on the cut, and lies the same (DeathScene.yaw). On the one hand, and on what is left of the other (end.wrist1), which slips (end.slides),
    and he goes down on his face, all of him, and lies in it (end.flat). Out of his eyes that arm is in front of him, and then the other. Caught, and turned over into his singer's arms (end.catch)."""
    land, slid, lift, knows, above, look, roll, crawl, w, w1, sl, flat, pov, tip, caught, no, end = (
        beat('end.' + k, 0) for k in ('land', 'slid', 'lift', 'knows', 'above', 'look', 'roll', 'crawl', 'wrist', 'wrist1', 'slides', 'flat', 'pov', 'tip', 'catch', 'no', 'fall_end'))
    a = dying('p5_fall', end)
    A, m = Stump(a), Arms.m
    A.lean(0, -14, 3).lean(.5, -34, 6, 0, OUTQ).lean(land - .8, -62, -3).lean(land, -96, 0, 0, INQ).lean(land + .22, -74, 3, 0, OUTQ).lean(land + .5, -93, -1, 0, INQ).lean(land + .7, -86, 0).lean(land + .9, -90, 0).lean(slid, -90, 0)
    A.lean(lift, -90, 0).lean(knows, -88, 1).lean(knows + .12, -84, 1, 0, OUTQ).lean(knows + 1.0, -88, 0).lean(above + .9, -90, 0).lean(look, -90, 0).lean(look + 1.2, -96, 0).lean(roll - .4, -94, 0)
    A.lean(roll, -90, -6).lean(roll + .55, -90, 62, 0, OUTQ).lean(roll + .85, -90, 38).lean(roll + 1.05, -90, 46).lean(roll + 1.65, -90, 150, 0, INQ).lean(roll + 1.85, -90, 184, 0, OUTQ).lean(roll + 2.05, -90, 178).lean(crawl - .02, -88, 180)
    A.lean(crawl, 88, 0, 0, 'lin').lean(crawl + .3, 50, -4)
    for d, g in (('drag1', 1), ('drag2', -1), ('drag3', 1)):
        t = beat('end.' + d, 0)
        A.lean(t + .02, 42, -5 * g).lean(t + .35, 58, 6 * g).lean(t + .95, 42, -2 * g)
    A.lean(w1 - .1, 46, -5).lean(w1 + .08, 50, 2, 0, OUTQ).lean(sl, 50, 2).lean(flat, 94, 3, 0, INQ).lean(flat + .14, 85, 2, 0, OUTQ).lean(flat + .30, 90, 1, 0, INQ).lean(flat + 1.9, 90, 1).lean(flat + 2.15, 86, 2).lean(flat + 2.5, 90, 1).lean(pov - .02, 90, 1).lean(pov, 0, 0, 0, 'lin').lean(caught - .02, 0, 0)
    # (over and round: DeathScene.yaw has the round)
    A.lean(caught, 46, 4, 0, 'lin').lean(caught + .25, 34, -2, 0, OUTQ).lean(caught + .5, 36, 0).lean(caught + 1.3, 14, -7).lean(caught + 2.3, -13, 0).lean(no, -12, 0).lean(end, -10, 1)
    OUT_R, OUT_L, FLAT_L = ([-3, 0, 96], 1.0, 0), m(([-3, 0, 88], 1.0, 0)), m(([-6, 0, 58], 1.0, 0))
    A.at(0, ([-60, 0, 60], 1.0, 0), m(([-40, 0, 70], 1.0, 0))).at(.6, ([-80, 0, 40], 1.0, 0), m(([-86, 0, 40], 1.1, 0)), OUTQ).at(land - .2, ([-70, 0, 70], 1.0, 0), m(([-60, 0, 80], 1.1, 0)))
    A.at(land + .08, ([-3, 0, 110], 1.0, 0), m(([-3, 0, 104], 1.0, 0)), INQ).at(land + .25, ([-24, 0, 104], 1.0, 0), m(([-26, 0, 98], 1.0, 0)), OUTQ).at(land + .5, OUT_R, OUT_L, INQ).at(slid, OUT_R, OUT_L).at(slid + 4, OUT_R, FLAT_L).at(lift, OUT_R, FLAT_L)
    LOOKS = lambda q=0: ([-96 + q, -8, 8 + q / 3], 2.0, 6)
    A.at(lift + .5, ([-40, 0, 60], 1.3, 2)).at(lift + 1.4, LOOKS()).at(knows, LOOKS())
    n = int((above - knows - .2) / .1)
    for i in range(n):                                                   # it shakes; and he cannot keep it up there
        A.at(knows + .15 + .1 * i, LOOKS((2.4 if i % 2 else -2.4) * (.5 + .5 * i / n)))
    A.at(above, LOOKS()).at(above + .5, ([-60, 0, 40], 1.4, 2)).at(above + .95, ([-3, 0, 82], 1.0, 0), None, INQ).at(roll, ([-3, 0, 82], 1.0, 0), FLAT_L)
    # that shoulder first: the other arm comes over him, and pulls
    A.at(roll + .5, ([-20, 0, 40], 1.0, 0), m(([-92, -34, 0], 1.2, 4)), OUTQ).at(roll + .95, ([-20, 0, 30], 1.0, 0), m(([-84, -20, 0], 1.1, 3))).at(roll + 1.6, ([-30, 0, 24], 1.0, 0), m(([-120, -20, 6], 1.3, 4)), INQ).at(crawl - .02, ([-60, 0, 30], 1.0, 0), m(([-140, 0, 16], 1.3, 2)))
    REACH_OUT, PULLED, WRIST = m(([-150, 0, 16], 1.45, 3)), m(([-70, 0, 34], 1.0, 0)), ([-84, 0, 32], 1.0, 0)
    A.at(crawl, WRIST, REACH_OUT, 'lin')
    for d in ('drag1', 'drag2', 'drag3'):
        t = beat('end.' + d, 0)
        A.at(t - .4, None, PULLED if d != 'drag1' else None).at(t - .02, ([-70, 0, 30], 1.0, 0), REACH_OUT).at(t + .12, None, REACH_OUT).at(t + .9, ([-100, 0, 34], 1.0, 0), PULLED)
    A.at(w1 - .14, ([-124, 0, 24], 1.0, 0), m(([-116, 0, 18], 1.1, 0))).at(w1, ([-86, 0, 30], 1.0, 0), None, INQ).at(sl, ([-86, 0, 30], 1.0, 0)).at(flat - .05, ([-30, 0, 86], 1.0, 0), m(([-130, 0, 30], 1.0, 0)), OUTQ).at(flat + .3, ([-10, 0, 92], 1.0, 0), m(([-150, 0, 24], 1.0, 0)), INQ).at(flat + 1.9, None, m(([-150, 0, 24], 1.0, 0))).at(flat + 2.4, None, m(([-142, 0, 20], 1.0, 0)))
    A.at(pov - .02, ([-10, 0, 92], 1.0, 0), m(([-142, 0, 20], 1.0, 0))).at(pov, ([-20, 0, 20], 1.0, 0), m(([-70, -22, 0], 1.2, 2)), 'lin').at(pov + 1.4, None, m(([-96, -22, 0], 1.45, 4))).at(tip - .6, None, m(([-90, -20, 0], 1.4, 4)))
    A.at(tip, ([-56, -18, 0], 1.0, 0), m(([-50, 0, 20], 1.0, 0))).at(tip + 1.6, ([-92, -20, 0], 1.0, 0)).at(tip + 2.4, ([-86, -20, 0], 1.0, 0)).at(caught - .02, ([-64, -18, 0], 1.0, 0), m(([-50, 0, 20], 1.0, 0)))
    A.at(caught, ([-40, 0, 30], 1.0, 0), m(([-130, 0, 10], 1.1, 0)), 'lin').at(caught + .8, ([-34, 0, 32], 1.0, 0), m(([-70, 0, 24], 1.0, 0))).at(caught + 2.2, HUNG, HUNG_L).at(end, HUNG, HUNG_L)
    A.breathe(slid + .3, lift, 1.6, 2.6).breathe(lift + .3, look, 1.4, 1.5).breathe(caught + 2.4, end, 1.6, 1.9)
    A.done(end, land)
    no_legs(a)
    a.scale('body', [(0, [1.1, .9, 1.1]), (.3, [1, 1, 1], OUTQ), (land - .03, [1, 1, 1]), (land + .04, [1.12, 1.12, .84]), (land + .3, [1, 1, 1])] + pants(slid, look, .9) + pants(crawl + .1, w - .1, .9) + pants(caught + .3, end, .9), 'lin')
    still_brows(a)
    return a


def b_p6_open():
    """BossState.P6_OPEN (boss/ShopScene, beats open.*): his ghost at his own window. Up from under the counter hat first, eyes shut; two hands down on the wood, and there they stay. Your
    coupon hangs in front of him: he bends to it, that is all, and pats it in under his apron. One arm out to his side, not looking: a taco lands in it; over to you. The little one's
    voucher: down to him, and dead still until the word is out. Then his arms open. No legs."""
    rise, see, late, coupon, read, real, took, cook, flip, give, given, little, out, fake, half, blank, fraud, tremble, back, house, wide, end = (
        beat('open.' + k, 0) for k in ('rise', 'see', 'late', 'coupon', 'read', 'real', 'took', 'cook', 'flip', 'give', 'given', 'little', 'out', 'fake', 'half', 'blank', 'fraud', 'tremble', 'back', 'house', 'wide', 'end'))
    a = B('p6_open', end, 'hold')
    a.vis('toque', True, []).vis('mustache', False, []).vis('fraud_coupon', False, [])
    no_legs(a)
    UNDER, UP = [0, -29, 0], [0, 0, 0]
    a.pos('root', [(0, UNDER), (rise, UNDER), (rise + .5, [0, -17, 0], OUTQ), (rise + .85, [0, -15.5, 0], IO), (rise + 1.35, [0, 1.2, 0], IO), (rise + 1.75, UP, IO)]
          + [(round(see + 1.6 * i, 2), [0, .5 if i % 2 else 0, 0], IO) for i in range(1, int((half - see) / 1.6))] + [(half, UP, IO), (back, UP)]
          + [(round(back + 1.5 * i, 2), [0, .8 if i % 2 else 0, 0], IO) for i in range(1, int((end - back) / 1.5) + 1)], 'lin')
    ON, PAT, SIDE, OVER, OPEN = ([-64, 0, 12], 1.62, 3), ([-74, -46, 0], 1.25, 5), ([-14, 0, 86], 1.6, 0), ([-84, 4, 6], 1.95, 5), ([-34, 0, 74], 1.7, 0)
    A, m = Arms(a), Arms.m
    A.both(0, ([0, 0, 10], 1, 0)).both(rise + .8, ([0, 0, 10], 1, 0)).both(rise + 1.02, ([-118, 0, 16], 1.5, 2), OUTQ).both(rise + 1.2, ON, INQ).both(took - .25, ON)
    A.at(took + .25, PAT, m(ON)).at(took + .42, ([-70, -40, 0], 1.2, 4)).at(took + .56, PAT).at(cook, PAT)                    # in under the apron, a pat
    A.at(cook + .45, SIDE).at(flip - .04, ([-14, 0, 90], 1.6, 0)).at(flip + .08, ([-14, 0, 78], 1.6, 0), None, OUTQ).at(flip + .3, SIDE)       # his arm knows where it will come down
    A.at(give - .35, SIDE).at(give, OVER).at(given + .1, OVER).at(given + .6, ON).both(house + .05, ON)
    A.both(house + .4, OPEN, OUTQ).both(house + 2.1, OPEN).both(house + 2.4, ([-24, 0, 96], 1.75, 0), IO).both(wide + .3, ([-20, 0, 104], 1.8, 0)).both(end, ([-20, 0, 100], 1.8, 0))
    A.done(end)
    a.rot('torso', [(0, [0, 0, 0]), (rise + 1.0, [-3, 0, 0]), (rise + 1.3, [11, 0, 0], IO), (see, [10, 0, 0]), (late - .1, [12, 0, 0], IO), (coupon, [12, 0, 0]), (read, [9, 0, 3], IO), (read + .7, [17, 0, 3], IO), (real - .1, [17, 0, 3]),
                    (real + .3, [8, 0, 0], IO), (took, [8, 0, 0]), (cook, [6, 0, 0], IO), (cook + .5, [4, 0, -4], IO), (flip, [4, 0, -4]), (flip + .1, [5, 0, -7], OUTQ), (flip + .4, [4, 0, -4], IO), (give, [15, 0, 0], IO), (given + .1, [15, 0, 0]),
                    (given + .7, [10, 0, 0], IO), (out, [10, 0, 0]), (fake - .1, [10, 0, -2]), (fake + .5, [21, 0, -5], IO), (back, [21, 0, -5]), (back + .8, [8, 0, 0], IO), (house, [9, 0, 0]), (house + .4, [-5, 0, 0], OUTQ), (house + 2.1, [-3, 0, 0]),
                    (house + 2.4, [-7, 0, 0], IO), (end, [-6, 0, 0])], 'lin')
    a.rot('body', [(0, [0, 0, 0]), (little + .5, [0, 0, 0]), (little + 1.1, [0, -9, 0], IO), (back + .3, [0, -9, 0]), (back + 1.0, [0, 0, 0], IO), (end, [0, 0, 0])], 'lin')
    a.scale('body', [(0, [1, 1, 1]), (rise + 1.2, [.97, 1.04, .97]), (rise + 1.5, [1.03, .97, 1.03], OUTQ), (see, [1, 1, 1], IO), (house + .1, [1, 1, 1]), (house + .4, [1.05, 1.02, 1.05], OUTQ), (wide, [1.02, 1, 1.02], IO), (end, [1.02, 1, 1.02])], 'lin')
    still_brows(a)
    a.acted = (round(half - .1, 2), round(tremble + .2, 2), [('open_late', late), ('open_real', real), ('open_house', house)])
    return a


# ------------------------------------------------------------------ his counter, ever after (boss/HostScene, client/HostPapon)

HOST_ON, HOST_SIDE, HOST_OVER = ([-64, 0, 12], 1.62, 3), ([-14, 0, 86], 1.6, 0), ([-84, 4, 6], 1.95, 5)          # (b_p6_open's: both hands on the wood; out for a taco; over to you)


def hosting(name, end, loop='hold'):
    a = B(name, end, loop)
    a.vis('toque', True, []).vis('mustache', False, []).vis('fraud_coupon', False, [])
    no_legs(a)
    still_brows(a)
    return a


@clean()
def b_p6_host():
    """8 s loop. Both hands on the counter, afloat, his weight going from the one to the other."""
    a = hosting('p6_host', 8.0, True)
    a.pos('root', [(2.0 * i, [0, .7 if i % 2 else 0, 0], IO) for i in range(5)], 'lin')
    a.rot('torso', [(0, [9, 0, 0]), (1.8, [10, 0, 2.5], IO), (3.6, [9, 0, 2.5], IO), (5.2, [11, 0, -2.5], IO), (7.0, [9, 0, -2.5], IO), (8.0, [9, 0, 0], IO)], 'lin')
    a.scale('body', [(2.0 * i, [1, 1.012 if i % 2 else 1, 1], IO) for i in range(5)], 'lin')
    A = Arms(a)
    A.both(0, HOST_ON)
    A.done(8.0)
    return a


@clean()
def b_p6_cook():
    """3 s (HostScene.COOK). A look over his shoulder at the fire, and his arm goes out to it (0.4); round to you again; the taco comes up off the griddle (1.8) and down in his hand (2.4),
    and he has not looked."""
    a, up, down, end = hosting('p6_cook', 3.0), 1.8, 2.4, 3.0
    A, m = Arms(a), Arms.m
    A.both(0, HOST_ON).at(.45, HOST_SIDE, m(HOST_ON), 'easeOutBack').at(.75, ([-14, 0, 78], 1.6, 0)).at(1.0, HOST_SIDE).at(up - .2, HOST_SIDE).at(up, ([-14, 0, 94], 1.6, 0), None, OUTQ)
    A.at(up + .25, HOST_SIDE).at(down, ([-14, 0, 90], 1.6, 0)).at(down + .1, ([-14, 0, 77], 1.6, 0), None, OUTQ).at(down + .32, HOST_SIDE).at(end, HOST_SIDE, m(HOST_ON))
    A.done(end)
    a.rot('torso', [(0, [9, 0, 0]), (.45, [6, 0, -5], IO), (1.1, [6, 0, -4]), (1.5, [5, 0, -3], IO), (down, [4, 0, -4], IO), (down + .1, [5, 0, -7], OUTQ), (down + .4, [4, 0, -4], IO), (end, [4, 0, -4])], 'lin')
    a.pos('root', [(0, [0, 0, 0]), (1.2, [0, .6, 0], IO), (down, [0, .3, 0], IO), (down + .1, [0, -.4, 0], OUTQ), (end, [0, 0, 0], IO)], 'lin')
    return a


@clean()
def b_p6_serve():
    """2 s (HostScene.SERVE). Over the counter with it, held out till you have it (0.7), and his hand back on the wood."""
    a, give, end = hosting('p6_serve', 2.0), .7, 2.0
    A, m = Arms(a), Arms.m
    A.at(0, HOST_SIDE, m(HOST_ON)).at(give - .2, HOST_OVER).at(give + .45, HOST_OVER).at(1.6, HOST_ON).at(end, HOST_ON, m(HOST_ON))
    A.done(end)
    a.rot('torso', [(0, [4, 0, -4]), (give - .2, [13, 0, 3], IO), (give + .45, [13, 0, 3]), (1.6, [9, 0, 0], IO), (end, [9, 0, 0])], 'lin')
    a.pos('root', [(0, [0, 0, 0]), (give, [0, .5, 0], IO), (end, [0, 0, 0], IO)], 'lin')
    return a


@clean()
def b_p6_greet():
    """2.5 s (HostScene.GREET). It is you: up off the wood, both his arms open; and down on it again."""
    a, end = hosting('p6_greet', 2.5), 2.5
    A, WIDE = Arms(a), ([-34, 0, 74], 1.7, 0)
    A.both(0, HOST_ON).both(.1, ([-68, 0, 12], 1.55, 3)).both(.45, WIDE, OUTQ).both(1.6, ([-24, 0, 92], 1.75, 0), IO).both(2.15, HOST_ON).both(end, HOST_ON)
    A.done(end)
    a.rot('torso', [(0, [9, 0, 0]), (.1, [11, 0, 0], IO), (.5, [-4, 0, 0], OUTQ), (1.6, [-5, 0, 2], IO), (2.15, [10, 0, 0], IO), (end, [9, 0, 0], IO)], 'lin')
    a.pos('root', [(0, [0, 0, 0]), (.45, [0, 1.4, 0], OUTQ), (1.6, [0, .8, 0], IO), (2.2, [0, -.3, 0], IO), (end, [0, 0, 0], IO)], 'lin')
    return a


# ------------------------------------------------------------------ Papon the Taquero, before anybody knows him (boss/StallScene, client/HostPapon)

# at the griddle he is turned round, a step back and a little to his right (px); the spatula is his weapon's little brother
AT_FIRE, LITTLE = [-5, 0, 10], [.52, .52, .52]


def stalling(name, end, loop='hold'):
    a = B(name, end, loop)
    a.vis('toque', True, []).vis('mustache', True, []).vis('fraud_coupon', False, [])
    still_brows(a)
    return a


def on_wood(x, up=0):
    """His hand on the counter, that many degrees across it."""
    return [-64 - up, x, 12], 1.62, 3


@clean(('r', 6.6, 8.1, 6))
def b_stall_idle():
    """10 s loop. "Come on, come on" with two fingers; the counter wiped, end to end; a look out one side of the window and the other; that mustache, twirled; his fingers on the wood."""
    a, end = stalling('stall_idle', 10.0, True), 10.0
    A, m = Arms(a), Arms.m
    A.both(0, HOST_ON).at(.4, ([-108, 2, 14], 1.25, 4), None, OUTQ)
    for i in range(3):
        A.at(.62 + .42 * i, ([-128, 2, 12], 1.12, 4)).at(.80 + .42 * i, ([-104, 2, 14], 1.28, 4), None, OUTQ)
    A.at(2.1, HOST_ON)
    A.at(2.2, None, m(HOST_ON))
    for i in range(6):
        A.at(2.55 + .38 * i, None, m(on_wood(-34 if i % 2 else 26)))
    A.at(4.9, None, m(HOST_ON))
    A.at(6.5, HOST_ON).at(6.95, ([-126, -44, 0], 1.12, 6)).at(7.15, ([-122, -38, 5], 1.12, 6)).at(7.35, ([-127, -46, 0], 1.12, 6)).at(7.55, ([-121, -36, 6], 1.14, 6)).at(7.8, ([-118, -30, 14], 1.2, 6), None, OUTQ).at(8.3, HOST_ON)
    for i in range(4):
        A.at(8.62 + .3 * i, on_wood(0, 7), None, OUTQ).at(8.72 + .3 * i, HOST_ON, None, INQ)
    A.both(end, HOST_ON)
    A.done(end)
    a.rot('torso', [(0, [9, 0, 0]), (.4, [13, 0, 2], IO), (1.7, [13, 0, 2]), (2.3, [11, 0, 0], IO)] + [(round(2.55 + .38 * i, 2), [13, 0, 2.5 if i % 2 else -2.5], IO) for i in range(6)]
          + [(5.0, [8, 0, 0], IO), (5.5, [12, 0, 0], IO), (6.4, [9, 0, 0], IO), (7.0, [3, 0, -3], IO), (7.8, [0, 0, -5], OUTQ), (8.4, [9, 0, 0], IO), (end, [9, 0, 0], IO)], 'lin')
    a.rot('body', [(0, [0, 0, 0]), (4.9, [0, 0, 0]), (5.25, [0, 26, 0], IO), (5.6, [0, 26, 0]), (5.95, [0, -26, 0], IO), (6.25, [0, -26, 0]), (6.6, [0, 0, 0], IO), (end, [0, 0, 0])], 'lin')
    a.rot('mustache', [(0, [0, 0, 0]), (6.95, [0, 0, 0]), (7.15, [0, 0, 8], IO), (7.35, [0, 0, -3], IO), (7.55, [0, 0, 9], IO), (7.8, [0, 0, 4], IO), (8.1, [0, 0, 0], 'easeOutBack'), (end, [0, 0, 0])], 'lin')
    a.rot('toque', [(0, [0, 0, 0]), (.5, [-3, 0, 0], IO), (1.0, [0, 0, 0], IO), (2.6, [0, 0, 0])] + [(round(2.7 + .38 * i, 2), [0, 0, -3 if i % 2 else 3], IO) for i in range(6)]
          + [(5.1, [0, 0, 0], IO), (5.35, [0, 0, 6], IO), (5.7, [0, 0, 0], IO), (6.0, [0, 0, -6], IO), (6.4, [0, 0, 0], IO), (end, [0, 0, 0])], 'lin')
    a.scale('body', [(1.25 * i, [1, 1.012 if i % 2 else 1, 1], IO) for i in range(9)], 'lin')
    return a


@clean(('r', 0, 3, 3))
def b_stall_order():
    """3 s loop. A hand behind his ear, the other on the wood, his nose nearly over the counter: yes; yes; and that too?"""
    a, end = stalling('stall_order', 3.0, True), 3.0
    A, m = Arms(a), Arms.m
    EAR = lambda q=0: ([-158 + q, 0, 24], 1.12, 3)
    A.both(0, HOST_ON).at(0, EAR()).at(.8, EAR(-4)).at(1.6, EAR(3)).at(2.3, EAR(-3)).at(end, EAR(), m(HOST_ON))
    A.done(end)
    nod = [(0, [15, 0, 4])]
    for t in (.35, .85, 1.75):
        nod += [(t, [14, 0, 4], IO), (round(t + .16, 2), [20, 0, 5], IO), (round(t + .36, 2), [15, 0, 4], IO)]
    a.rot('torso', nod + [(2.4, [12, 0, 7], IO), (end, [15, 0, 4], IO)], 'lin')
    a.rot('body', [(0, [0, -8, 0]), (2.0, [0, -8, 0]), (2.4, [0, 4, 0], IO), (end, [0, -8, 0], IO)], 'lin')
    a.rot('toque', [(0, [0, 0, 0])] + [k for t in (.35, .85, 1.75) for k in ((round(t + .06, 2), [0, 0, 0]), (round(t + .24, 2), [5, 0, 0], IO), (round(t + .46, 2), [0, 0, 0], IO))] + [(end, [0, 0, 0])], 'lin')
    a.scale('body', [(0, [1, 1, 1]), (1.5, [1, 1.012, 1], IO), (end, [1, 1, 1], IO)], 'lin')
    return a


@clean()
def b_stall_got():
    """1.5 s, of which the line has 1.1: a slap on the wood, a finger at whoever ordered, and he is going."""
    a, end = stalling('stall_got', 1.5), 1.5
    A, m = Arms(a), Arms.m
    A.at(0, ([-150, 0, 24], 1.12, 3), m(HOST_ON)).at(.16, ([-150, 0, 20], 1.2, 3), m(on_wood(0, 26)), OUTQ).at(.3, ([-96, 3, 8], 1.7, 5), m(HOST_ON), INQ).at(.75, ([-92, 3, 8], 1.6, 5)).at(1.15, ([-40, 0, 20], 1.1, 0), m(([-40, 0, 20], 1.1, 0))).at(end, ([-30, 0, 18], 1, 0), m(([-30, 0, 18], 1, 0)))
    A.done(end)
    a.rot('torso', [(0, [15, 0, 4]), (.16, [5, 0, 0], OUTQ), (.32, [17, 0, -3], 'easeOutBack'), (.8, [14, 0, -2], IO), (end, [5, 0, 0], IO)], 'lin')
    a.pos('root', [(0, [0, 0, 0]), (.16, [0, 1.2, 0], OUTQ), (.3, [0, 0, 0], INQ), (end, [0, 0, 0])], 'lin')
    a.rot('toque', [(0, [0, 0, 0]), (.2, [-5, 0, 0], IO), (.4, [6, 0, 0], IO), (.7, [0, 0, 0], IO), (end, [0, 0, 0])], 'lin')
    return a


def frying(name, last):
    """4 s (StallScene.PASS). Round to the fire in two hops, the spatula in his fist; it is turned over at 1.3; salt; and up at 2.85: again, and a look back over the counter;
    or, the last time ({@code last}), over his shoulder: he is round before it is, and it comes down in his hand (3.55)."""
    a, end, flip, toss, caught = stalling(name, 4.0), 4.0, 1.3, 2.85, 3.55
    a.scale('big_spatula', [(0, HIDDEN), (.3, HIDDEN), (.34, LITTLE), (toss + .28, LITTLE), (toss + .32, HIDDEN), (end, HIDDEN)], 'lin')
    a.scale('salt_shaker', [(0, HIDDEN), (1.6, HIDDEN), (1.64, SHOWN), (2.5, SHOWN), (2.54, HIDDEN), (end, HIDDEN)], 'lin')
    a.rot('root', [(0, [0, 0, 0]), (.12, [0, 0, 0]), (.62, [0, 180, 0], IO), (toss + .1, [0, 180, 0]), (toss + .56, [0, 360, 0], IO), (end, [0, 360, 0])], 'lin')
    a.pos('root', [(0, [0, 0, 0]), (.12, [0, -.4, 0], IO), (.38, [AT_FIRE[0] * .5, 2.6, AT_FIRE[2] * .5], OUTQ), (.62, AT_FIRE, INQ), (toss + .1, AT_FIRE), (toss + .32, [AT_FIRE[0] * .5, 2.8, AT_FIRE[2] * .5], OUTQ), (toss + .56, [0, 0, 0], INQ), (end, [0, 0, 0])], 'lin')
    A, m = Arms(a), Arms.m
    LOW, UP, WAIT, HIPS = ([-54, 14, 8], 1.45, 4), ([-98, 10, 10], 1.35, 4), ([-60, 12, 8], 1.4, 4), ([-20, 0, -44], 1, 0)
    A.at(0, ([-30, 0, 18], 1, 0), m(([-30, 0, 18], 1, 0))).at(.7, WAIT, m(([-24, 0, 30], 1, 0)))
    for t in (.85, 1.02):                                                # under it
        A.at(t, ([-52, 20, 8], 1.5, 4)).at(t + .09, ([-56, 6, 8], 1.4, 4))
    for t in (flip, toss):
        A.at(t - .1, LOW).at(t + .06, UP, None, OUTQ).at(t + .3, UP if t == flip else ([-120, 0, 24], 1.2, 2))
    A.k['arm_r'] = sorted([k for k in A.k['arm_r']], key=lambda k: k[0])
    A.at(flip + .62, WAIT).k['arm_r'].sort(key=lambda k: k[0])
    A.at(1.55, None, m(([-24, 0, 30], 1, 0))).at(1.72, None, m(([-98, 24, 6], 1.3, 4)), OUTQ)
    for i in range(4):
        A.at(1.8 + .16 * i, None, m(([-88, 24, 6], 1.3, 4))).at(1.88 + .16 * i, None, m(([-100, 24, 6], 1.3, 4)))
    A.at(2.65, None, m(([-24, 0, 30], 1, 0)))
    if last:
        A.at(caught - .12, ([-88, 0, 34], 1.55, 4), m(HOST_ON)).at(caught + .06, ([-74, 0, 30], 1.5, 4), None, OUTQ).at(caught + .3, ([-86, 0, 32], 1.55, 4), None, 'easeOutBack').at(end, ([-86, 0, 32], 1.55, 4), m(HOST_ON))
    else:
        A.at(toss + .6, ([-96, 0, 30], 1.2, 3), m(HOST_ON)).at(toss + .85, ([-104, 0, 26], 1.25, 3)).at(end, ([-30, 0, 18], 1, 0), m(([-30, 0, 18], 1, 0)))
    A.done(end)
    a.rot('torso', [(0, [5, 0, 0]), (.3, [-3, 0, 4], IO), (.7, [13, 0, 0], IO), (flip - .1, [16, 0, 0], IO), (flip + .08, [6, 0, 0], OUTQ), (flip + .5, [12, 0, 0], IO), (1.72, [10, 0, -5], IO), (2.45, [13, 0, -4], IO), (toss - .1, [17, 0, 0], IO), (toss + .08, [2, 0, 0], OUTQ),
                    (toss + .4, [0, 0, -5], IO), (toss + .62, [10, 0, 2], IO), (caught + .06, [13, 0, 4], OUTQ), (end, [9, 0, 2] if last else [5, 0, 0], IO)], 'lin')
    a.rot('toque', [(0, [0, 0, 0]), (.35, [-6, 0, 7], IO), (.75, [7, 0, 0], IO), (1.0, [0, 0, 0], IO), (flip + .12, [-6, 0, 0], IO), (flip + .4, [0, 0, 0], IO), (toss + .14, [-7, 0, 0], IO), (toss + .4, [0, 0, 10], IO), (toss + .72, [0, 0, -5], IO), (toss + .95, [0, 0, 0], IO), (end, [0, 0, 0])], 'lin')
    a.scale('body', [(0, [1, 1, 1]), (.12, [1.03, .96, 1.03], IO), (.38, [.98, 1.04, .98], OUTQ), (.66, [1.04, .95, 1.04], INQ), (.85, [1, 1, 1], IO), (toss + .3, [.98, 1.04, .98], IO), (toss + .6, [1.04, .95, 1.04], IO), (toss + .8, [1, 1, 1], IO), (end, [1, 1, 1])], 'lin')
    return a


@clean()
def b_stall_cook():
    return frying('stall_cook', False)


@clean()
def b_stall_plate():
    return frying('stall_plate', True)


@clean()
def b_stall_serve():
    """1.5 s (StallScene.SERVE). Over the counter with it (0.6), into their hands (0.75), and the flat of the other hand down on the bell (1.1)."""
    a, give, bell, end = stalling('stall_serve', 1.5), .75, 1.1, 1.5
    A, m = Arms(a), Arms.m
    A.at(0, ([-86, 0, 32], 1.55, 4), m(HOST_ON)).at(give - .15, ([-80, 4, 6], 2.0, 5)).at(give + .15, ([-80, 4, 6], 2.0, 5)).at(1.3, HOST_ON)
    A.at(bell - .3, None, m(HOST_ON)).at(bell - .12, None, m(([-92, 10, 20], 1.45, 3)), OUTQ).at(bell, None, m(([-62, 10, 20], 1.6, 3)), INQ).at(bell + .12, None, m(([-72, 8, 18], 1.6, 3)), OUTQ).at(end, HOST_ON, m(HOST_ON))
    A.done(end)
    a.rot('torso', [(0, [9, 0, 2]), (give - .15, [21, 0, 3], IO), (give + .15, [21, 0, 3]), (bell, [12, 0, -3], IO), (end, [9, 0, 0], IO)], 'lin')
    a.rot('toque', [(0, [0, 0, 0]), (.35, [-4, 0, 0], IO), (give, [5, 0, 0], IO), (bell - .1, [0, 0, 0], IO), (bell + .14, [3, 0, 4], IO), (end, [0, 0, 0], IO)], 'lin')
    return a


SHUT_LINE = BEATS_FILE['lines'].get('vendor_closed', {'len': 2.9})['len']


@clean(('rl', .3, 1.1, 6))
def b_stall_shut():
    """BossState.STALL_SHUT. No more tacos: both hands, crossed and out; up at the sky; and on his last word two fingers snap over his shoulder (StallScene.shutAt) and he waves till the shutter
    has all of him."""
    t0, end = .2, 6.0
    snap = round(t0 + SHUT_LINE - .3, 2)
    a = stalling('stall_shut', end)
    A, m = Arms(a), Arms.m
    X = ([-84, -26, 4], 1.3, 6)
    A.both(0, HOST_ON).both(t0 + .22, X, OUTQ).both(t0 + .5, ([-82, 26, 24], 1.35, 4), 'easeOutBack').both(t0 + .78, X).both(t0 + 1.05, ([-82, 26, 24], 1.35, 4), 'easeOutBack')
    sun = round(t0 + SHUT_LINE * .52, 2)
    A.at(sun + .1, None, m(HOST_ON)).at(sun + .15, ([-150, 0, 26], 1.3, 2), None, 'easeOutBack').at(snap - .22, ([-146, 0, 30], 1.3, 2)).at(snap - .05, ([-140, 0, 40], 1.15, 2)).at(snap + .06, ([-152, 0, 34], 1.3, 2), None, OUTQ)
    for i in range(5):
        A.at(snap + .4 + .26 * i, ([-130, 0, 14 if i % 2 else 40], 1.25, 3))
    A.done(end)
    a.rot('torso', [(0, [9, 0, 0]), (t0 + .25, [13, 0, 0], OUTQ), (t0 + .55, [7, 0, 2], IO), (t0 + .8, [12, 0, 0], IO), (t0 + 1.1, [7, 0, -2], IO), (sun + .2, [-4, 0, -4], IO), (snap, [2, 0, -3], IO), (snap + .1, [6, 0, 0], OUTQ), (snap + 1.0, [10, 0, 3], IO), (end, [9, 0, 0], IO)], 'lin')
    a.rot('toque', [(0, [0, 0, 0]), (t0 + .4, [4, 0, 0], IO), (t0 + .7, [-3, 0, 0], IO), (t0 + 1.0, [3, 0, 0], IO), (sun + .3, [-5, 0, 0], IO), (snap + .2, [3, 0, 3], IO), (snap + .6, [0, 0, 0], IO), (end, [0, 0, 0])], 'lin')
    a.scale('body', [(0, [1, 1, 1]), (1.5, [1, 1.012, 1], IO), (3.0, [1, 1, 1], IO), (4.5, [1, 1.012, 1], IO), (end, [1, 1, 1], IO)], 'lin')
    return a


@clean(('rl', 2.6, 4.2, 7))
def b_stall_open():
    """5 s (BossState.STALL_OPEN). The shutter goes up on both his arms over his head, stretching (0.2 to 1.4); they come down open to everybody ("Good morning", 1.3), clap, and rub: to work."""
    a, end = stalling('stall_open', 5.0), 5.0
    A, m = Arms(a), Arms.m
    A.both(0, ([-150, 0, 26], 1.2, 2)).both(.5, ([-164, 0, 34], 1.45, 1), IO).both(1.05, ([-158, 0, 38], 1.45, 1)).both(1.45, ([-40, 0, 72], 1.6, 0), OUTQ).both(2.3, ([-34, 0, 78], 1.6, 0)).both(2.75, ([-84, 10, 6], 1.3, 6)).both(2.92, ([-80, -24, 2], 1.25, 7), INQ)
    for i in range(5):
        k = 9 if i % 2 else -9
        A.at(3.15 + .17 * i, ([-80 + k, -23, 2], 1.25, 7), m(([-80 - k, -23, 2], 1.25, 7)))
    A.both(4.5, HOST_ON)
    A.done(end)
    a.rot('torso', [(0, [-2, 0, 0]), (.5, [-9, 0, 2], IO), (1.05, [-7, 0, -2], IO), (1.45, [8, 0, 0], OUTQ), (2.3, [5, 0, 2], IO), (2.92, [13, 0, 0], IO), (4.0, [11, 0, 0], IO), (4.5, [9, 0, 0], IO), (end, [9, 0, 0])], 'lin')
    a.rot('toque', [(0, [0, 0, 0]), (.6, [-6, 0, 0], IO), (1.2, [-3, 0, 0], IO), (1.65, [6, 0, 0], IO), (2.0, [0, 0, 0], IO), (end, [0, 0, 0])], 'lin')
    a.scale('body', [(0, [1, 1, 1]), (.6, [.98, 1.05, .98], IO), (1.1, [.98, 1.05, .98]), (1.5, [1.03, .97, 1.03], OUTQ), (1.9, [1, 1, 1], IO), (end, [1, 1, 1])], 'lin')
    return a


@clean()
def b_p5_you():
    """BossState.P5_YOU: held up. Somebody's steps; he looks up (end.up). What he sees is not you (end.flash); and it is (end.it): and all of it goes out of his shoulders, and he
    smiles (end.itsyou): it is true; and in to you, for the rest of it (end.face_you). His head round to his singer (end.what), and what he tells him he tells the air (end.warrior); and up at you (end.lookyou)."""
    up, flash, it, its, face, goes, what, says, looks, end = (beat('end.' + k, 0) for k in ('up', 'flash', 'it', 'itsyou', 'face_you', 'goes', 'what', 'warrior', 'lookyou', 'you_end'))
    a = dying('p5_you', end)
    A, m = Stump(a), Arms.m
    A.lean(0, -10, 1).lean(up - .1, -8, 2).lean(up + 1.6, -14, 0).lean(it, -15, 0).lean(it + .5, -18, 0).lean(its + .9, -11, -2).lean(face - .5, -12, -2).lean(face + .35, -5, 0).lean(goes, -6, 0).lean(goes + 1.4, -10, 0)
    A.lean(what + .3, -10, 0).lean(what + 1.4, -11, -5).lean(says - .2, -11, -5).lean(says + .9, -13, 1).lean(looks, -13, 1).lean(looks + 1.4, -14, 0).lean(end, -13, 0)
    A.at(0, HUNG, HUNG_L).at(end, HUNG, HUNG_L)
    A.breathe(.2, it - .1, 1.4, 2.6).breathe(it + .6, face - .4, 1.3, 3.0).breathe(goes + 1.4, end, 1.3, 3.2)
    A.done(end)
    no_legs(a)
    a.scale('body', [(0, [1, 1, 1])] + pants(.3, it - .2, .5) + [(round(it + .8, 2), [1.03, 1.03, 1.03], IO), (round(its + .8, 2), [.98, .98, .98], IO), (end, [1, 1, 1], IO)], 'lin')
    still_brows(a)
    return a


@clean()
def b_p5_goodbye():
    """BossState.P5_GOODBYE. All of it said to you, with nothing left to say it with (end.waited, end.time); the one hand he has on the scar, where it hurts; and round over his shoulder
    at the throne with nobody on it (end.worry)."""
    waited, time, nods, worry, end = (beat('end.' + k, 0) for k in ('waited', 'time', 'nods', 'worry', 'goodbye_end'))
    a = dying('p5_goodbye', end)
    A, m = Stump(a), Arms.m
    A.lean(0, -13, 0).lean(waited + .4, -9, -2).lean(waited + 3.2, -11, 0).lean(time - .2, -13, 0).lean(time + .5, -8, 1).lean(nods, -10, 0).lean(worry - .3, -11, 0).lean(worry + .7, -17, 7).lean(end - .6, -15, 6).lean(end, -14, 2)
    A.at(0, HUNG, HUNG_L).at(time - 1.4, None, HUNG_L).at(time, None, m(HOLDS_SCAR)).at(end - .8, None, m(HOLDS_SCAR)).at(end, HUNG, HUNG_L)
    A.breathe(0, end, 1.4, 3.2)
    A.done(end)
    no_legs(a)
    breathing(a, end, .010, 3.1)
    still_brows(a)
    return a


@clean()
def b_p5_loose():
    """BossState.P5_LOOSE. The sky goes (end.day), and he knows what it is (end.begun). It all goes (end.quake). His one hand out to you (end.hurry); and round and up, behind him, at the
    throne (end.point), and there it stays until you have gone (end.take, end.go). His singer turns him to see it (end.turnhim): as slowly as you climb."""
    begun, quake, hurry, wild, point, take, go, steps, turn, beside, end = (beat('end.' + k, 0) for k in ('begun', 'quake', 'hurry', 'wild', 'point', 'take', 'go', 'steps', 'turnhim', 'beside', 'loose_end'))
    heaves = [beat('end.heave%d' % i, 0) for i in (1, 2, 3)]
    a = dying('p5_loose', end)
    A, m = Stump(a), Arms.m
    A.lean(0, -14, 2).lean(.35, -20, 0, 0, OUTQ).lean(begun - .25, -21, 0).lean(begun + .08, -1, -4, 0, OUTQ)
    n = 0                                                              # (the user: "needs to look more frantic") up at it, at the other side of it, at you: he cannot stay on any of it
    while begun + .40 + .26 * n < quake - .12:
        A.lean(begun + .40 + .26 * n, (-19, -6, -15, -3)[n % 4], (7, -8, 4, -6)[n % 4], 0, OUTQ)
        n += 1
    A.lean(quake, -10, -1).lean(quake + .18, -22, 5, 0, OUTQ)
    k = 0
    while quake + .5 + k * .42 < hurry - .3:                              # thrown about
        A.lean(quake + .5 + k * .42, -17 + 3 * math.sin(k * 2.1), 4 * math.sin(k * 1.4 + 1))
        k += 1
    A.lean(hurry, -14, 0).lean(hurry + .3, -2, -3, 0, OUTQ).lean(hurry + 2.2, -4, 2).lean(wild + .3, -18, 4, 0, OUTQ).lean(point, -14, 0).lean(point + .35, -10, -7, 0, OUTQ).lean(take + 1.6, -8, -6)
    A.lean(go - .12, -15, -4).lean(go + .1, -1, -9, 0, OUTQ).lean(go + 1.0, -4, -8).lean(steps + .6, -12, 0).lean(turn, -12, 0)
    # three goes at it (DeathScene.round): his weight over onto that arm, his singer lifts, he pushes; and down, and a breath; he has his face to it by the last, and he looks up it
    for i, h in enumerate(heaves):
        A.lean(h - .05, -7, -4).lean(h + .3, 7, 9 - i, 0, IO).lean(h + .75, 4, 11 - 2 * i, 1.4, IO).lean(h + 1.2, -4, 2, 0, INQ).lean(h + 1.4, -9, -2, 0, OUTQ)
    A.lean(beside + .2, -10, 0).lean(beside + 1.6, -17, 1).lean(end, -14, 0)
    ASK = lambda q=0: m(([-92 + q, 0, 14], 1.45, 4))
    BACK, THERE = m(([58, 0, 152], 2.0, 0)), m(([62, 0, 156], 2.5, 0))
    A.at(0, HUNG, HUNG_L).at(begun - .2, HUNG, HUNG_L).at(begun + .1, ([-50, 0, 36], 1.0, 0), m(([-112, 0, 30], 1.1, 2)), OUTQ)
    for i in range(int((quake - begun - .35) / .11)):
        A.at(begun + .22 + .11 * i, ([-46 + (5 if i % 2 else -5), 0, 38], 1.0, 0), m(([-108 + (5 if i % 2 else -5) + 14 * math.sin(i * .5), 0, 30 + 8 * math.sin(i * .37)], 1.1, 2)))
    A.at(quake, ([-30, 0, 34], 1.0, 0), m(([-60, 0, 36], 1.0, 0))).at(quake + .2, ([-20, 0, 50], 1.0, 0), m(([-20, 0, 54], 1.1, 0)), OUTQ).at(hurry - .3, HUNG, HUNG_L).at(hurry + .15, None, ASK(), OUTQ)
    for i in range(int((wild - hurry - .4) / .14)):
        A.at(hurry + .3 + i * .14, None, ASK(2.5 if i % 2 else -2.5))
    A.at(wild + .3, None, m(([-60, 0, 30], 1.1, 0))).at(point - .1, None, m(([-20, 0, 60], 1.1, 0))).at(point + .1, None, m(([20, 0, 110], 1.3, 0))).at(point + .32, None, BACK, OUTQ).at(go - .12, None, m(([44, 0, 150], 1.25, 0))).at(go + .08, None, THERE, OUTQ)
    A.at(steps + .3, None, THERE).at(steps + .9, None, m(([10, 0, 90], 1.2, 0))).at(steps + 1.7, HUNG, HUNG_L)
    PUSH, PUSH_L, LIFTED = ([-30, 0, 42], 1.0, 0), m(([-34, 0, 46], 1.25, 0)), m(([-12, 0, 30], 1.0, 0))
    for h in heaves:                                                       # what there is of the one arm, and the hand of the other, down on the sand and against it
        A.at(h - .25, HUNG, LIFTED).at(h + .1, PUSH, PUSH_L, OUTQ).at(h + .8, ([10, 0, 40], 1.0, 0), m(([16, 0, 44], 1.25, 0))).at(h + 1.4, HUNG, LIFTED)
    A.at(beside + .2, HUNG, HUNG_L).at(end, HUNG, HUNG_L)
    A.breathe(steps + 1.8, turn, 1.2, 5.5).breathe(beside + .4, end, 1.2, 5.5)
    A.done(end)
    no_legs(a)
    breathing(a, go - .1, .012, 1.8)
    still_brows(a)
    return a


@clean()
def b_p5_throne():
    """BossState.P5_THRONE. You sat down. It goes through him (end.pulse); and he stops, with everything else (end.still). Then the morning comes over him, and he can breathe (end.himback)."""
    pulse, still, him, end = (beat('end.' + k, 0) for k in ('pulse', 'still', 'himback', 'throne_end'))
    a = dying('p5_throne', end)
    A, m = Stump(a), Arms.m
    A.lean(0, -14, 0).lean(pulse + .1, -13, 0).lean(pulse + .3, -21, 2, 0, OUTQ).lean(still - .1, -17, 1).lean(still, -17, 1, 0, 'lin').lean(him, -17, 1, 0, 'lin').lean(him + .5, -19, 1).lean(him + 1.9, -8, 0).lean(end, -11, 0)
    FLUNG, FLUNG_L = ([-22, 0, 40], 1.0, 0), m(([-22, 0, 38], 1.05, 0))
    A.at(0, HUNG, HUNG_L).at(pulse + .1, HUNG, HUNG_L).at(pulse + .3, FLUNG, FLUNG_L, OUTQ).at(still, FLUNG, FLUNG_L).at(him, FLUNG, FLUNG_L, 'lin').at(him + 1.6, HUNG, HUNG_L).at(end, HUNG, HUNG_L)
    A.breathe(him + 2.0, end, 1.2, 3.4)
    A.done(end)
    no_legs(a)
    a.scale('body', [(0, [1, 1, 1]), (him, [1, 1, 1]), (him + .8, [1.04, 1.04, 1.04], IO), (him + 2.0, [.985, .985, .985], IO)] + [(round(him + 2 + 1.7 * i, 2), [1 + .010 * (i % 2)] * 3, IO) for i in range(1, int((end - him - 2) / 1.7))], 'lin')
    still_brows(a)
    return a


@clean()
def b_p5_farewell():
    """BossState.P5_FAREWELL. Up at you: a breath of a laugh, and it suits you (end.suits). To his singer (end.asks): play me something. He comes round in front of him (end.round_): which one?
    He smiles, and leans in to him, eye to eye (end.one): you know which one. The man goes to pieces (end.breaks), and he lets him (end.cant). They are
    calling him (end.name), all of them (end.all): that arm goes up to them (end.lifts), and they are quiet. We'll be fine: and what he has of a hand is on him (end.fine). He listens. There is a flower on that wrist, and he
    has a look at it (end.petal), and lets it be. Up to you (end.warm); one word (end.amigo). Then he is flowers (end.word), and he does not stir for any of it."""
    suits, asks, play, comes, which, smile, one, breaks, cant, name, alls, lifts, fine, up, song, petal, wide, warm, amigo, word, end = (
        beat('end.' + k, 0) for k in ('suits', 'asks', 'play', 'round_', 'which', 'smile', 'one', 'breaks', 'cant', 'name', 'all', 'lifts', 'fine', 'stands_up', 'song', 'petal', 'wide', 'warm', 'amigo', 'word', 'gone'))
    a = dying('p5_farewell', end)
    A, m = Stump(a), Arms.m
    beatlen = 60 / 95.7
    A.lean(0, -11, 0).lean(suits - .2, -13, 0)
    for i in range(3):                                                    # (it hurts to)
        A.lean(suits + .10 + .26 * i, -15, 1).lean(suits + .22 + .26 * i, -10.5, 0)
    A.lean(suits + 1.3, -16, 1).lean(asks, -15, 0).lean(asks + .8, -11, -5).lean(comes + .3, -11, -5).lean(comes + 2.3, -10, 1).lean(smile, -10, 1).lean(one - .1, -7, 1).lean(one + .6, -2, 2).lean(breaks, -2, 2).lean(breaks + 1.0, -5, 0)
    A.lean(cant + 4.9, -4, 0).lean(cant + 5.9, 1, -4).lean(name, 0, -4).lean(name + 1.0, -9, 1).lean(alls + 1.4, -12, 3).lean(alls + 3.0, -11, -3).lean(lifts - .1, -10, -2).lean(lifts + .8, -15, 4).lean(lifts + 2.6, -13, 1).lean(fine - .5, -8, 1)
    A.lean(fine, -4, 1).lean(fine + 2.6, -5, 0).lean(up + .6, -6, 0).lean(up + 2.4, -12, -2).lean(song, -12, -2)
    for i in range(1, int((petal - song - .4) / (4 * beatlen)) + 1):     # with it, only just
        A.lean(song + i * 4 * beatlen, -11 + (i % 2), 2.2 if i % 2 else -2.2)
    A.lean(petal + 1.0, -8, 4).lean(petal + 4.0, -9, 4).lean(wide - .5, -11, 1).lean(warm - .4, -14, 2).lean(warm + 1.2, -17, 2).lean(amigo - .1, -17, 2).lean(amigo + .25, -11, -4).lean(amigo + 1.3, -15, 0).lean(word, -14, 0).lean(end, -12, 0)
    SEES, HIGH, TO_HIM = ([-62, -8, 18], 1.0, 2), ([-152, 0, 14], 1.35, 0), m(([-70, 0, 8], 1.35, 3))
    A.at(0, HUNG, HUNG_L).at(lifts, None, HUNG_L).at(lifts + .8, None, m(HIGH), OUTQ).at(lifts + 1.5, None, m(([-138, 0, 14], 1.35, 0))).at(lifts + 2.1, None, m(HIGH)).at(fine - 1.1, None, m(([-142, 0, 14], 1.35, 0))).at(fine - .1, None, TO_HIM).at(up - .2, None, TO_HIM).at(up + 1.2, None, HUNG_L)
    A.at(petal, HUNG).at(petal + 1.3, SEES).at(petal + 3.4, SEES).at(petal + 4.8, HUNG).at(end, HUNG, HUNG_L)
    A.breathe(comes, one - .2, 1.0, 3.2).breathe(warm - 1.5, amigo - .2, 1.0, 3.6)
    A.done(end)
    no_legs(a)
    breathing(a, word, .008, 3.6)
    still_brows(a)
    return a


def b_p4_goodtime():
    """BossState.P4_GOODTIME (held from its last pose until the first sung word). Round to you: "COME ON!!!", both arms thrown open and all of him behind it; the house goes up and his arms
    with it (p4.erupt); down at you again, one hand out to you, palm up: "SHOW ME..." (p4.show), "A GOOD TIME!!!", and it is a fist; his eyes (p4.glint); and he is in it (p4.go)."""
    line, erupt, show, glint, go = beat('p4.goodtime', 14), beat('p4.erupt', 45), beat('p4.show', 78), beat('p4.glint', 120), beat('p4.go', 134)
    end = round(go + 6.0, 2)
    a = B('p4_goodtime', end, 'hold')
    A = Arms(a)
    UP, OUT = ([-16, 0, 143], 1.9, 0), ([-62, 0, 34], 1.5, 4)
    A.both(0, A.LOW).both(line - .2, ([-30, 0, 24], 1.0, 2)).both(line + .16, A.WIDER, OUTQ).both(line + .5, A.WIDE).both(line + .72, ([-40, 0, 40], 1.2, 2)).both(line + .95, A.WIDER, OUTQ)
    A.both(max(line + 1.0, erupt - .05), A.WIDER).both(erupt + .28, UP, OUTQ).both(show - .3, UP)
    A.at(show + .1, OUT, A.m(A.HIP)).at(show + .75, OUT, A.m(A.HIP)).at(show + 1.0, ([-46, 0, 40], 1.2, 3), A.m(A.HIP)).at(show + 1.2, ([-40, 0, 62], 1.6, 2), None, OUTQ).at(glint, ([-40, 0, 58], 1.5, 2), A.m(A.HIP)).both(go + .5, ([-62, -10, 26], 1.2, 3))
    A.done(end)
    a.rot('torso', [(0, [0, 0, 0]), (line - .2, [9, 0, 0], IO), (line + .16, [-13, 0, 0], OUTQ), (line + .72, [-4, 0, 0], IO), (line + .95, [-17, 0, 0], OUTQ), (erupt + .28, [-20, 0, 0], OUTQ), (show - .3, [-16, 0, 0]),
                    (show + .1, [6, 0, 3], IO), (show + .75, [7, 0, 3]), (show + 1.2, [-3, 0, 0], OUTQ), (glint, [2, 0, 0], IO), (go, [6, 0, 0], IO), (go + .5, [12, 0, 0], IO), (end, [12, 0, 0])], 'lin')
    a.pos('root', [(0, [0, 0, 0]), (line - .2, [0, -.9, 0], IO), (line + .16, [0, .5, 0], OUTQ), (line + .4, [0, 0, 0], IO), (go, [0, 0, 0]), (go + .4, [0, -1.0, 0], OUTQ), (end, [0, -1.0, 0])], 'lin')
    for leg, g in (('leg_r', 1), ('leg_l', -1)):
        a.rot(leg, [(0, [0, 0, 4 * g]), (line, [0, 0, 9 * g], IO), (go, [0, 0, 9 * g]), (go + .4, [-22 * g, 0, 12 * g], OUTQ), (end, [-22 * g, 0, 12 * g])], 'lin')
    a.scale('body', [(0, [1, 1, 1]), (line - .1, [1, .98, 1]), (line + .16, [1.05, 1.04, 1.05], OUTQ), (erupt, [1.02, 1.02, 1.02]), (erupt + .3, [1.06, 1.05, 1.06], OUTQ), (show, [1.02, 1.02, 1.02]), (end, [1.02, 1.02, 1.02])], 'lin')
    still_brows(a)
    return a


def b_d_serpientes():
    """8.0 s (BossState.P4_SERPIENTES). In the air: both arms flung up to the sky, summoning (0.1-0.6, "My serpents...
    FEAST!"); then his right arm sweeps down at you, sending Ouros (0.3-0.9) and his left Boros (1.5-2.1); arms open,
    watching them come, laughing."""
    a = god(B('d_serpientes', 8.0, 'hold'))
    a.rot('arm_r', [(0, HAM_CARRY), (0.15, [-168, 0, 40], 'easeOutBack'), (0.5, [-170, 0, 40]), (0.85, POINT_R, 'easeOutExpo'), (1.5, POINT_R),
                    (2.2, [-60, 0, 70], 'easeInOutSine'), (8.0, [-64, 0, 72])], 'lin')
    stretch(a, 'arm_r', [(0, 1.1), (0.5, 1.8), (0.85, 1.8), (1.5, 1.8), (2.2, 1.3), (8.0, 1.3)])
    a.rot('arm_l', [(0, [-40, 0, -40]), (0.15, [-168, 0, -40], 'easeOutBack'), (1.5, [-170, 0, -40]), (2.0, [-95, 6, -4], 'easeOutExpo'), (2.6, [-95, 6, -4]),
                    (3.2, [-60, 0, -70], 'easeInOutSine'), (8.0, [-64, 0, -72])], 'lin')
    stretch(a, 'arm_l', [(0, 1), (0.15, 1.8), (2.0, 1.8), (2.6, 1.8), (3.2, 1.3), (8.0, 1.3)])
    a.rot('torso', [(0, [-6, 0, 0]), (0.3, [-28, 0, 0], 'easeOutBack'), (0.85, [12, -10, 0], 'easeOutExpo'), (2.0, [12, 10, 0], 'easeOutExpo'),
                    (3.2, [-18, 0, 0], 'easeInOutSine'), (8.0, [-16, 0, 0])], 'lin')
    flying_legs(a, 8.0, 22)
    return a


def b_d_flechas():
    """6.5 s (BossState.P4_FLECHAS). Hovering with the bow: three arrows up into the sky (draws from 0.4, 1.6, 2.8; looses at
    0.7, 1.9, 3.1), then three straight at you, fast (4.3, 4.6, 4.9 off one long draw)."""
    a = god(B('d_flechas', 6.5, 'hold'))
    up_l = [-150, 0, -10]
    at_l = [-92, 0, -6]
    a.rot('arm_l', [(0, [-24, 0, -30]), (0.35, up_l, 'easeOutBack'), (3.3, up_l), (3.8, at_l, 'easeInOutSine'), (5.2, at_l), (6.5, [-40, 0, -40], 'easeInOutSine')], 'lin')
    stretch(a, 'arm_l', [(0, 1), (0.35, 1.35), (5.2, 1.35), (6.5, 1)])
    keys = [(0, [-24, 0, 30])]
    drawn, arrow = [], []
    for d, l in ((0.4, 0.7), (1.6, 1.9), (2.8, 3.1)):
        keys += [(d, NOCK_R, 'easeOutQuad'), (round(l - 0.05, 2), [-152, 30, 44], 'easeInOutSine'), (round(l + 0.1, 2), [-110, 50, 90], 'easeOutExpo')]
        drawn += [(round(d + 0.1, 2), True), (l, False)]
        arrow += [(d, True), (l, False)]
    for d, l in ((4.1, 4.3), (4.4, 4.6), (4.7, 4.9)):
        keys += [(d, [-100, -50, 4], 'easeOutQuad'), (round(l - 0.03, 2), [-96, 28, 40], 'easeInOutSine'), (round(l + 0.08, 2), [-70, 50, 80], 'easeOutExpo')]
        drawn += [(round(d + 0.05, 2), True), (l, False)]
        arrow += [(d, True), (l, False)]
    keys += [(6.5, [-30, 0, 30], 'easeInOutSine')]
    a.rot('arm_r', keys, 'lin')
    a.vis('bow_drawn', False, drawn)
    a.vis('aztec_arrow', False, arrow)
    a.rot('torso', [(0, [-6, 0, 0]), (0.35, [-22, -12, 0]), (3.3, [-22, -12, 0]), (3.8, [0, -16, 0], 'easeInOutSine'), (5.2, [0, -16, 0]), (6.5, [-6, 0, 0])], 'lin')
    flying_legs(a, 6.5, 22)
    for t in (0.7, 1.9, 3.1, 4.3, 4.6, 4.9):
        a.sound(t, 'whoosh')
    return a


def b_d_fly():
    """1.0 s loop. El Rey de los Muertos in the air between moves: upright, the hammer up at his shoulder, the left fist low
    and ready, legs trailing, rising and falling on each wingbeat; a little swagger in the hips (the fiesta never stops)."""
    a = god(B('d_fly', 1.0, True))
    a.pos('root', [(0, [0, 0, 0]), (0.4, [0, 1.8, 0]), (1.0, [0, 0, 0])])
    a.rot('torso', [(0, [-6, 6, 0]), (0.5, [-10, -6, 0]), (1.0, [-6, 6, 0])])
    a.rot('arm_r', [(0, HAM_CARRY), (0.4, [-156, 8, 44]), (1.0, HAM_CARRY)])
    stretch(a, 'arm_r', [(0, 1.1)])
    a.rot('arm_l', [(0, [-28, 0, -30]), (0.4, [-36, 0, -36]), (1.0, [-28, 0, -30])])
    flying_legs(a, 1.0)
    return a


def b_d_martillo():
    """3.2 s (BossState.P4_MARTILLO, 64 t). Gone in a flash (0.3) and there beside you, already swinging: the forehand
    (0.5), the backhand (1.0) with the body twisting into each; up (1.4), the hammer wound back over his head at the top;
    down (2.0) and the hammer driven into the floor (2.2); the recovery."""
    a = god(B('d_martillo', 3.2, 'hold'))
    hammer_arm(a, [(0, HAM_CARRY), (0.3, [-100, 60, 60], 'easeInOutSine'), (0.42, [-104, 70, 60]), (0.5, [-92, -60, 10], 'easeOutExpo'),
                   (0.8, [-96, -72, 6]), (0.92, [-100, -76, 4]), (1.0, [-92, 66, 60], 'easeOutExpo'), (1.25, [-110, 50, 50]),
                   (1.6, HAM_BACK, 'easeOutQuad'), (2.0, HAM_BACK), (2.2, HAM_SLAM, 'easeInExpo'), (2.6, HAM_SLAM), (3.2, HAM_CARRY, 'easeInOutSine')],
               [(0, 1.1), (0.42, 1.3), (0.5, 1.8, 'easeOutExpo'), (0.92, 1.4), (1.0, 1.8, 'easeOutExpo'), (1.6, 1.3), (2.2, 1.6), (2.6, 1.6), (3.2, 1.1)])
    a.rot('arm_l', [(0, [-28, 0, -30]), (0.42, [-60, 30, -50]), (0.5, [-40, 0, -80], 'easeOutExpo'), (0.92, [-60, -20, -40]),
                    (1.0, [-90, 40, -20], 'easeOutExpo'), (1.6, [-200, 0, -10], 'easeOutQuad'), (2.0, [-200, 0, -10]),
                    (2.2, [-60, 0, -6], 'easeInExpo'), (2.6, [-60, 0, -6]), (3.2, [-28, 0, -30], 'easeInOutSine')], 'lin')
    a.rot('torso', [(0, [0, 0, 0]), (0.42, [6, 40, 0]), (0.5, [10, -40, 0], 'easeOutExpo'), (0.92, [10, -44, 0]), (1.0, [10, 46, 0], 'easeOutExpo'),
                    (1.25, [0, 20, 0]), (1.6, [-24, 0, 0], 'easeOutQuad'), (2.0, [-26, 0, 0]), (2.2, [42, 0, 0], 'easeInExpo'), (2.6, [38, 0, 0]),
                    (3.2, [0, 0, 0], 'easeInOutSine')], 'lin')
    a.pos('root', [(0, [0, 0, 0]), (0.25, [0, -2, 0]), (0.35, [0, 0, 0]), (1.3, [0, -2.4, 0], 'easeOutQuad'), (1.45, [0, 0, 0]),
                   (2.2, [0, -3, 0], 'easeInExpo'), (2.6, [0, -2.8, 0]), (3.2, [0, 0, 0], 'easeInOutSine')], 'lin')
    for leg, sgn in (('leg_r', 1), ('leg_l', -1)):
        a.rot(leg, [(0, [0, 0, 5 * sgn]), (0.5, [-20 if sgn > 0 else 14, 0, 8 * sgn]), (1.0, [14 if sgn > 0 else -20, 0, 8 * sgn]),
                    (1.3, [-30, 0, 10 * sgn]), (1.6, [20, 0, 6 * sgn]), (2.2, [-40 if sgn > 0 else 30, 0, 12 * sgn], 'easeInExpo'),
                    (2.6, [-40 if sgn > 0 else 30, 0, 12 * sgn]), (3.2, [0, 0, 5 * sgn])], 'lin')
    a.scale('body', [(0, [1.04, 1.03, 1.04]), (2.2, [1.2, 0.86, 1.2], 'easeInExpo'), (2.5, [1.04, 1.03, 1.04])], 'lin')
    # the wrist: the hammer is held at a right angle to the forearm (gen_muertos_papon.hammer); for the swings it turns the
    # head out along the blow, at the top of the wind-up it hangs down his back, and for the slam it whips forward in line
    # with the arm so the head meets the floor
    a.rot('spirit_hammer', [(0, [0, 0, 0]), (0.42, [0, 0, 0]), (0.5, [50, 0, 0], 'easeOutExpo'), (0.92, [40, 0, 0]),
                            (1.0, [50, 0, 0], 'easeOutExpo'), (1.25, [30, 0, 0]), (1.6, [0, 0, 0], 'easeOutQuad'), (2.0, [0, 0, 0]),
                            (2.2, [70, 0, 0], 'easeInExpo'), (2.6, [70, 0, 0]), (3.2, [0, 0, 0], 'easeInOutSine')], 'lin')
    a.sound(0.4, 'swing').sound(0.9, 'swing').sound(1.4, 'whoosh').sound(2.2, 'slam')
    return a


def b_d_gigante():
    """1.2 s loop (BossState.P4_GIGANTE, AI-held). Perched in the air at his end of the arena, playing the spirit guitar
    for El Gigante (his hands are client/BossModel.shred): leaning back, knees bouncing, headbanging on the beat, the hips
    swinging; the wings beat on (the form controller)."""
    a = god(B('d_gigante', 1.2, True))
    guitar_slung(a)
    st = gp('strum')
    a.rot('arm_r', [(0, st[:3])], 'lin')
    stretch(a, 'arm_r', [(0, st[3])])
    a.rot('torso', [(0, [-18, 8, 0]), (0.3, [4, 0, 0], 'easeInQuad'), (0.6, [-18, -8, 0]), (0.9, [4, 0, 0], 'easeInQuad'), (1.2, [-18, 8, 0])])
    a.pos('root', [(0, [0, 0, 0]), (0.3, [0, -1.0, 0]), (0.6, [0, 0, 0]), (0.9, [0, -1.0, 0]), (1.2, [0, 0, 0])])
    for leg, s in (('leg_r', 1), ('leg_l', -1)):
        a.rot(leg, [(0, [-30 if s > 0 else 20, 0, 14 * s]), (0.6, [20 if s > 0 else -30, 0, 14 * s]), (1.2, [-30 if s > 0 else 20, 0, 14 * s])])
    return a


def b_d_grieta():
    """10.0 s (BossState.P4_GRIETA, 200 t). Down in front of you like a stone, fists over his head (0-0.7); both fists
    smashed into the floor (0.7); onto his knees, both hands in the crack, prying (1.0-2.2), straining harder; and he
    tears it open (2.2), arms wrenched apart, roaring; he holds it open on his knees, arms wide, shaking with the strain,
    glaring at you (to 8.9); "¡Ciérrate!" (8.9) and both palms clapped together (9.3): shut; up (to 10)."""
    a = god(B('d_grieta', 10.0, 'hold'))
    # the hammer in his right fist turned down along the arm for the smash and the prying (held upright otherwise)
    a.rot('spirit_hammer', [(0, [0, 0, 0]), (0.6, [0, 0, 0]), (0.7, [70, 0, 0], 'easeInExpo'), (1.0, [90, 0, 0], 'easeOutQuad'),
                            (9.4, [90, 0, 0]), (10.0, [0, 0, 0], 'easeInOutSine')], 'lin')
    a.pos('root', [(0, [0, 2, 0]), (0.6, [0, 0, 0]), (0.7, [0, -4.4, 0], 'easeInQuad'), (9.4, [0, -4.4, 0]), (10.0, [0, 0, 0], 'easeInOutSine')], 'lin')
    a.rot('leg_r', [(0, [10, 0, 6]), (0.7, [-84, 0, 10], 'easeInQuad'), (9.4, [-84, 0, 10]), (10.0, [0, 0, 6], 'easeInOutSine')], 'lin')
    a.rot('leg_l', [(0, [10, 0, -6]), (0.7, [-84, 0, -10], 'easeInQuad'), (9.4, [-84, 0, -10]), (10.0, [0, 0, -6], 'easeInOutSine')], 'lin')
    pry_r, pry_l = [-46, -30, 6], [-46, 30, -6]
    wide_r, wide_l = [-40, 0, 80], [-40, 0, -80]
    strain = lambda base, sgn: [(round(2.6 + 0.12 * i, 2), [base[0] + (3 if i % 2 else -3), base[1], base[2] + (4 if i % 2 else -4) * sgn])
                                for i in range(int((8.7 - 2.6) / 0.12))]
    for arm, sgn, pry, wide in (('arm_r', 1, pry_r, wide_r), ('arm_l', -1, pry_l, wide_l)):
        keys = [(0, [-176, 0, 10 * sgn]), (0.6, [-180, 0, 6 * sgn]), (0.7, [-50, 0, 6 * sgn], 'easeInExpo'), (1.0, pry, 'easeOutQuad')]
        keys += [(round(1.0 + 0.2 * i, 2), [pry[0] + (4 if i % 2 else -4), pry[1] + (6 if i % 2 else 0) * sgn, pry[2]]) for i in range(6)]
        keys += [(2.1, [pry[0], pry[1] - 10 * sgn, pry[2]]), (2.3, wide, 'easeOutExpo')] + strain(wide, sgn)
        keys += [(8.9, wide), (9.25, [-80, -40 * sgn, 0], 'easeInExpo'), (9.6, [-82, -42 * sgn, 0]), (10.0, [-28, 0, 26 * sgn], 'easeInOutSine')]
        a.rot(arm, keys, 'lin')
        stretch(a, arm, [(0, 1.4), (0.7, 1.6), (1.0, 1.6), (2.3, 1.7), (8.9, 1.7), (9.25, 1.5), (10.0, 1)])
    a.rot('torso', [(0, [0, 0, 0]), (0.7, [40, 0, 0], 'easeInQuad'), (1.0, [44, 0, 0]), (2.1, [48, 0, 0]), (2.3, [-20, 0, 0], 'easeOutExpo'),
                    (3.0, [-12, 0, 0]), (8.9, [-14, 0, 0]), (9.25, [24, 0, 0], 'easeInExpo'), (9.6, [20, 0, 0]), (10.0, [0, 0, 0], 'easeInOutSine')], 'lin')
    a.scale('body', [(0, [1.04, 1.03, 1.04]), (0.7, [1.22, 0.84, 1.22], 'easeInQuad'), (1.0, [1.04, 1.03, 1.04]), (2.1, [1.0, 0.97, 1.0]),
                     (2.3, [1.12, 1.1, 1.12], 'easeOutExpo'), (3.0, [1.06, 1.05, 1.06]), (9.25, [1.12, 0.94, 1.12], 'easeInExpo'),
                     (9.6, [1.04, 1.03, 1.04]), (10.0, [1.04, 1.03, 1.04])], 'lin')
    a.sound(0.7, 'slam').sound(1.2, 'grunt').sound(1.8, 'grunt').sound(2.2, 'roar').sound(9.3, 'slam')
    return a


def b_d_petalos():
    """1.0 s loop (BossState.P4_PETALOS, AI-held). The spin (the entity turns 24° a tick): a dancer's whirl over the floor,
    the hammer flung out at arm's length, the left arm up over his head, leaning out into it, the legs tucked."""
    a = god(B('d_petalos', 1.0, True))
    a.rot('arm_r', [(0, [-100, 0, 96]), (0.5, [-96, 0, 100]), (1.0, [-100, 0, 96])])
    stretch(a, 'arm_r', [(0, 1.6)])
    a.rot('arm_l', [(0, [-176, 0, -20]), (0.5, [-170, 0, -30]), (1.0, [-176, 0, -20])])
    stretch(a, 'arm_l', [(0, 1.3)])
    a.rot('root', [(0, [0, 0, 10]), (0.5, [0, 0, 14]), (1.0, [0, 0, 10])])
    a.rot('torso', [(0, [-8, 0, 0]), (0.5, [-12, 0, 0]), (1.0, [-8, 0, 0])])
    a.rot('leg_r', [(0, [-40, 0, 10])], 'lin')
    a.rot('leg_l', [(0, [20, 0, -20])], 'lin')
    a.sound(0, 'whoosh')
    return a


CANCION_BEAT = 0.47      # Cancion del Mariachi, about 127.5 bpm (the band plays it in phase four)


def b_d_conduct():
    """4 beats loop (BossState.P4_PAPEL, P4_VELAS). Conducting the dead's fiesta with the hammer: it beats time on every
    beat (down, out, up), the left hand flung out at the floor on each downbeat, the hips swaying to it."""
    L = round(CANCION_BEAT * 4, 2)
    a = god(B('d_conduct', L, True))
    r = [(0, [-150, 0, 30])]
    l = [(0, [-40, 0, -40])]
    tor = [(0, [-6, 8, 0])]
    for i in range(4):
        t = round(CANCION_BEAT * i, 2)
        r += [(t, [-176, 0, 20] if i % 2 == 0 else [-120, 20, 70], 'easeInOutSine')]
        if i % 2 == 0:
            l += [(t, [-100, 20, -60], 'easeOutBack'), (round(t + CANCION_BEAT * 0.6, 2), [-50, 0, -50])]
        tor += [(t, [-6, 10 if i % 2 == 0 else -10, 0], 'easeInOutSine')]
    r.append((L, [-150, 0, 30]))
    l.append((L, [-40, 0, -40]))
    tor.append((L, [-6, 8, 0]))
    a.rot('arm_r', r, 'lin')
    a.rot('arm_l', l, 'lin')
    a.rot('torso', tor, 'lin')
    stretch(a, 'arm_r', [(0, 1.3)])
    stretch(a, 'arm_l', [(0, 1.4)])
    flying_legs(a, L, 14)
    return a


def b_d_danza():
    """2 beats loop (BossState.P4_DANZA). Over the ring of dancers he dances too: zapateado in the air, the left hand
    clapping against the hammer's haft on the off-beat, the hips and shoulders rolling."""
    L = round(CANCION_BEAT * 2, 2)
    h = round(L / 2, 2)
    a = god(B('d_danza', L, True))
    a.rot('arm_r', [(0, [-140, -30, 20]), (h, [-130, -40, 10]), (L, [-140, -30, 20])])
    stretch(a, 'arm_r', [(0, 1.2)])
    a.rot('arm_l', [(0, [-60, 20, -60]), (round(h - 0.08, 2), [-120, 50, -20], 'easeInQuad'), (h, [-128, 56, -14]), (L, [-60, 20, -60])])
    stretch(a, 'arm_l', [(0, 1.2), (h, 1.5), (L, 1.2)])
    a.rot('torso', [(0, [-6, 14, 4]), (h, [-6, -14, -4]), (L, [-6, 14, 4])])
    a.pos('root', [(0, [0, 0, 0]), (round(L / 4, 2), [0, 1.2, 0]), (h, [0, 0, 0]), (round(L * 0.75, 2), [0, 1.2, 0]), (L, [0, 0, 0])])
    a.rot('leg_r', [(0, [-40, 0, 6]), (h, [20, 0, 6]), (L, [-40, 0, 6])])
    a.rot('leg_l', [(0, [20, 0, -6]), (h, [-40, 0, -6]), (L, [20, 0, -6])])
    a.sound(h, 'snap')
    return a


def b_d_tzompantli():
    """2.0 s loop (BossState.P4_TZOMPANTLI; PaponBossEntity.TZOMP_SLAMS every 40 t from 28). On his feet in the middle of the
    floor: the hammer and his left fist hauled up over his head (0-1.15), held at the top, shaking with it, and both fists
    smashed down into the floor (1.4) as the skull posts burst out of it; bent over the impact, a roar, up again."""
    a = god(B('d_tzompantli', 2.0, True))
    up_r, up_l = [-176, 0, 14], [-176, 0, -14]
    down_r, down_l = [-60, -10, 8], [-60, 10, -8]
    for arm, sgn, up, down in (('arm_r', 1, up_r, down_r), ('arm_l', -1, up_l, down_l)):
        a.rot(arm, [(0, [-40, 0, 24 * sgn]), (1.0, up, 'easeInOutSine'), (1.15, [up[0] - 4, up[1], up[2] + 4 * sgn]), (1.25, up),
                    (1.4, down, 'easeInExpo'), (1.7, [-56, -6 * sgn, 10 * sgn]), (2.0, [-40, 0, 24 * sgn], 'easeInOutSine')], 'lin')
        stretch(a, arm, [(0, 1.2), (1.0, 1.65), (1.4, 1.5), (2.0, 1.2)])
    a.rot('spirit_hammer', [(0, [0, 0, 0]), (1.25, [0, 0, 0]), (1.4, [80, 0, 0], 'easeInExpo'), (1.8, [80, 0, 0]), (2.0, [0, 0, 0], 'easeInOutSine')], 'lin')
    a.rot('torso', [(0, [4, 0, 0]), (1.0, [-22, 0, 0], 'easeInOutSine'), (1.25, [-24, 0, 0]), (1.4, [42, 0, 0], 'easeInExpo'), (1.7, [36, 0, 0]),
                    (2.0, [4, 0, 0], 'easeInOutSine')], 'lin')
    a.pos('root', [(0, [0, 0, 0]), (1.0, [0, 1.2, 0], 'easeInOutSine'), (1.25, [0, 1.4, 0]), (1.4, [0, -2.2, 0], 'easeInExpo'), (1.75, [0, -2.0, 0]),
                   (2.0, [0, 0, 0], 'easeInOutSine')], 'lin')
    for leg, s in (('leg_r', 1), ('leg_l', -1)):
        a.rot(leg, [(0, [0, 0, 4 * s]), (1.25, [0, 0, 6 * s]), (1.4, [-40, 0, 16 * s], 'easeInExpo'), (1.75, [-36, 0, 14 * s]), (2.0, [0, 0, 4 * s], 'easeInOutSine')], 'lin')
    a.scale('body', [(0, [1.04, 1.03, 1.04]), (1.25, [1.0, 1.08, 1.0]), (1.4, [1.2, 0.86, 1.2], 'easeInExpo'), (1.6, [1.06, 1.02, 1.06]),
                     (2.0, [1.04, 1.03, 1.04])], 'lin')
    a.sound(1.4, 'slam').sound(1.5, 'roar')
    return a


def b_d_luna():
    """1.3 s loop (BossState.P4_LUNA, a volley every 26 t). Calling the moon down: the hammer and the left fist thrust up at it
    on each volley, the body arched back, then a breath."""
    a = god(B('d_luna', 1.3, True))
    a.rot('arm_r', [(0, [-150, 0, 30]), (0.15, [-178, 0, 10], 'easeOutExpo'), (0.7, [-174, 0, 14]), (1.3, [-150, 0, 30], 'easeInOutSine')], 'lin')
    a.rot('arm_l', [(0, [-140, 0, -40]), (0.15, [-176, 0, -14], 'easeOutExpo'), (0.7, [-170, 0, -18]), (1.3, [-140, 0, -40], 'easeInOutSine')], 'lin')
    stretch(a, 'arm_r', [(0, 1.2), (0.15, 1.7, 'easeOutExpo'), (0.7, 1.6), (1.3, 1.2)])
    stretch(a, 'arm_l', [(0, 1.2), (0.15, 1.7, 'easeOutExpo'), (0.7, 1.6), (1.3, 1.2)])
    a.rot('torso', [(0, [-14, 0, 0]), (0.15, [-30, 0, 0], 'easeOutExpo'), (0.7, [-28, 0, 0]), (1.3, [-14, 0, 0], 'easeInOutSine')], 'lin')
    a.scale('body', [(0, [1.04, 1.03, 1.04]), (0.15, [0.98, 1.1, 0.98], 'easeOutExpo'), (0.6, [1.05, 1.04, 1.05]), (1.3, [1.04, 1.03, 1.04])], 'lin')
    flying_legs(a, 1.3, 16)
    return a



def b_d_rage():
    """4.0 s (BossState.P4_RAGE, 80 t: a stage of phase four breaking). Hanging in the air, he clutches his skull in both hands,
    shaking (it is getting away from him); wrenches them free and flings his arms wide and back, arched, screaming (1.4), the
    whole of him shuddering; then both fists down and forward at you (3.3), and he holds there, heaving."""
    a = god(B('d_rage', 4.0, 'hold'))
    clutch_r, clutch_l = [-150, -40, -20], [-150, 40, 20]
    wide_r, wide_l = [-150, 0, 100], [-150, 0, -100]
    fist_r, fist_l = [-80, -16, 18], [-80, 16, -18]
    for arm, sgn, clutch, wide, fist in (('arm_r', 1, clutch_r, wide_r, fist_r), ('arm_l', -1, clutch_l, wide_l, fist_l)):
        keys = [(0, [-30, 0, 20 * sgn]), (0.35, clutch, 'easeOutBack')]
        keys += [(round(0.45 + 0.1 * i, 2), [clutch[0] + (4 if i % 2 else -4), clutch[1], clutch[2] + (3 if i % 2 else -3) * sgn]) for i in range(9)]
        keys += [(1.4, wide, 'easeOutExpo')]
        keys += [(round(1.5 + 0.09 * i, 2), [wide[0] + (5 if i % 2 else -5), wide[1], wide[2] + (5 if i % 2 else -5) * sgn]) for i in range(19)]
        keys += [(3.3, fist, 'easeInExpo'), (3.55, [fist[0] - 6, fist[1], fist[2]]), (4.0, fist)]
        a.rot(arm, keys, 'lin')
        stretch(a, arm, [(0, 1.1), (0.35, 1.0), (1.4, 1.7, 'easeOutExpo'), (3.2, 1.7), (3.3, 1.5), (4.0, 1.4)])
    tor = [(0, [0, 0, 0]), (0.35, [18, 0, 0], 'easeOutQuad')]
    tor += [(round(0.45 + 0.1 * i, 2), [18 + (3 if i % 2 else -3), 6 if i % 2 else -6, 0]) for i in range(9)]
    tor += [(1.4, [-34, 0, 0], 'easeOutExpo')]
    tor += [(round(1.5 + 0.09 * i, 2), [-34 + (3 if i % 2 else -3), 0, 4 if i % 2 else -4]) for i in range(19)]
    tor += [(3.3, [22, 0, 0], 'easeInExpo'), (4.0, [16, 0, 0])]
    a.rot('torso', tor, 'lin')
    a.scale('body', [(0, [1.04, 1.03, 1.04]), (0.35, [1.0, 0.96, 1.0]), (1.4, [1.16, 1.14, 1.16], 'easeOutExpo'), (3.2, [1.1, 1.1, 1.1]),
                     (3.3, [1.18, 0.92, 1.18], 'easeInExpo'), (3.6, [1.06, 1.05, 1.06]), (4.0, [1.06, 1.05, 1.06])], 'lin')
    flying_legs(a, 4.0, 20)
    a.sound(0.35, 'grunt').sound(1.4, 'roar').sound(3.3, 'slam')
    return a


def b_d_juicio():
    """2.0 s loop (BossState.P4_JUICIO). El Juicio Final: hanging high over the middle, arms out wide, fists clenched and
    trembling, the head thrown back and snapping forward, the body jolting as the power tears through him (losing control);
    every other beat a fist driven down at the floor."""
    a = god(B('d_juicio', 2.0, True))
    for arm, sgn in (('arm_r', 1), ('arm_l', -1)):
        keys = [(round(0.1 * i, 2), [-110 + (6 if i % 2 else -6), 0, (96 + (6 if i % 3 == 0 else -2)) * sgn]) for i in range(20)]
        if arm == 'arm_r':
            keys = [k for k in keys if not (0.8 <= k[0] <= 1.2)] + [(0.85, [-40, -10, 30], 'easeInExpo'), (1.05, [-36, -10, 26]), (1.25, [-108, 0, 96], 'easeOutQuad')]
        else:
            keys = [k for k in keys if not (1.8 <= k[0] <= 2.0) and k[0] > 0.2] + [(0.0, [-110, 0, -96]), (0.1, [-40, 10, -30], 'easeInExpo'), (0.25, [-108, 0, -96], 'easeOutQuad')]
        keys.sort(key=lambda k: k[0])
        keys.append((2.0, keys[0][1]))
        a.rot(arm, keys, 'lin')
        stretch(a, arm, [(0, 1.6), (1.0, 1.7), (2.0, 1.6)])
    a.rot('torso', [(round(0.1 * i, 2), [-22 + (8 if i % 4 == 0 else -2 if i % 2 else 3), 5 if i % 3 == 0 else -4, 0]) for i in range(20)] + [(2.0, [-14, 5, 0])], 'lin')
    a.scale('body', [(0, [1.08, 1.06, 1.08]), (0.5, [1.12, 1.1, 1.12]), (1.0, [1.06, 1.05, 1.06]), (1.5, [1.13, 1.1, 1.13]), (2.0, [1.08, 1.06, 1.08])])
    flying_legs(a, 2.0, 20)
    a.sound(0.85, 'grunt')
    return a

# ---- (2026-10-04) the Final Guardian's story retold (the throne, the prophecy, Moctezuma) and his grand moves

P4_BEAT = 9.28 / 20                  # a beat of Persona Ideal (boss/Fiesta.BEAT), seconds


def stroll(a, walks, end, swing=19, keep=True):
    """His legs over the walks (seconds, from .. to), a foot down every 0.65 s (boss/TaleCues.PACE); a little weight on each; still and square between. Not kept:
    the keys, for a clip that has more to say with them (settle_legs)."""
    legs, low = {1: [(0, [0, 0, 4])], -1: [(0, [0, 0, -4])]}, [(0, [0, 0, 0])]
    for go, stop in walks:
        for g in (1, -1):
            legs[g].append((round(go, 2), [0, 0, 4 * g], IO))
        low.append((round(go, 2), [0, 0, 0], IO))
        n = int((stop - go) / .65 + 1e-6)
        for i in range(n):
            t, side = go + .65 * i, 1 if i % 2 == 0 else -1
            for g in (1, -1):
                legs[g].append((round(t + .6, 2), [(-swing if g == side else swing * .8), 0, 4 * g], IO))
            low += [(round(t + .3, 2), [0, .5, 0], IO), (round(t + .62, 2), [0, -.3, 0], IO)]
        for g in (1, -1):
            legs[g].append((round(stop + .35, 2), [0, 0, 4 * g], IO))
        low.append((round(stop + .35, 2), [0, 0, 0], IO))
    if keep:
        settle_legs(a, legs, low, end)
    return legs, low


def settle_legs(a, legs, low, end):
    for g, bone in ((1, 'leg_r'), (-1, 'leg_l')):
        a.rot(bone, [(round(k[0], 2), *k[1:]) for k in legs[g]] + [(end, legs[g][-1][1])], 'lin')
    a.pos('root', [(round(k[0], 2), *k[1:]) for k in low] + [(end, low[-1][1])], 'lin')


BEHIND = ([38, -36, 6], 1.1, 0)          # his hands clasped at his back: he is telling a story


# (2026-12-24, scene 5 for good) on the edge of the stage: his hands on it either side of him, his boots over it
SAT = ([-6, 0, 24], 1, 0)
SITTING = {1: [-80, 0, 6], -1: [-80, 0, -6]}


def seat(legs, low, down=None, up=None):
    """Up onto the edge of it ({@code down}: hop, sat) or off it ({@code up}: up, landed), for his legs and the height of him (px): seated he is a leg's length lower."""
    if down:
        hop, sat = down
        for g in (1, -1):
            legs[g] += [(hop, [0, 0, 4 * g]), (hop + .16, [-34, 0, 5 * g], 'easeOutQuad'), (sat, [-92, 0, 6 * g], 'easeOutQuad'), (sat + .28, [-66, 0, 6 * g], IO), (sat + .55, [-84, 0, 6 * g], IO), (sat + .8, SITTING[g], IO)]
        low += [(hop - .32, [0, 0, 0]), (hop - .06, [0, -.7, 0], IO), (hop + .1, [0, 0, 0], 'easeOutQuad'), (sat, [0, -4, 0], 'easeInQuad')]
    else:
        off, land = up
        for g in (1, -1):
            legs[g] += [(0, SITTING[g]), (off, SITTING[g]), (off + .18, [-46, 0, 5 * g], 'easeInQuad'), (land - .08, [-14, 0, 4 * g]), (land, [0, 0, 4 * g], 'easeOutQuad')]
        low += [(0, [0, -4, 0]), (off, [0, -4, 0]), (off + .2, [0, -2.6, 0], 'easeInQuad'), (land - .02, [0, 0, 0], 'easeOutQuad'), (land + .1, [0, -1.0, 0], 'easeOutQuad'), (land + .42, [0, 0, 0], IO)]


def squash(a, end, falls):
    """The breath in him, and what it does to him to come down on something (seconds, how hard)."""
    n = max(1, round(end / 2.6))
    ks = [(round(end * (i + k) / n, 2), [1 + .007 * h, 1 + .012 * h, 1 + .012 * h], IO) for i in range(n) for k, h in ((.42, 1), (1, 0))]
    for t, hard in falls:
        ks = [k for k in ks if not t - .2 < k[0] < t + .75] + [(round(t - .04, 2), [1 - .3 * hard, 1 + .4 * hard, 1 - .3 * hard], IO), (round(t + .06, 2), [1 + .8 * hard, 1 - hard, 1 + .8 * hard], 'easeOutQuad'), (round(t + .26, 2), [1 - .2 * hard, 1 + .25 * hard, 1 - .2 * hard], IO), (round(t + .5, 2), [1, 1, 1], IO)]
    a.scale('body', [(0, [1, 1, 1])] + sorted(ks, key=lambda k: k[0]), 'lin')


@clean()
def b_p4_prophecy():
    """BossState.P4_PROPHECY (boss/TaleScene walks and turns him). Over to the band's stage, hands clasped behind his back: "Ten thousand years, amigo..."; round, his back to
    it (p4.stop1), both hands to the edge, up (p4.hop) and down on it (p4.sat); all the air goes out of him. "You see that throne up there?" (p4.throne): a thumb over his
    shoulder, and not a look; "I never sat on it." and the hand is back on the boards before "Not one time." (p4.once). The coupon out from behind him (p4.coupon_out), looked
    at, "I knew it was real, the moment I saw it. I had to see..." lowered, a breath, and put at you: "if YOU were." (p4.you); and away."""
    go, stop, hop, sat, line, once, out, cp, you, away, end = (beat('p4.' + n, d) for n, d in (
        ('go1', 6), ('stop1', 132), ('hop', 154), ('sat', 164), ('throne', 208), ('once', 262), ('coupon_out', 330), ('coupon', 364), ('you', 484), ('coupon_away', 527), ('prophecy_end', 549)))
    a = B('p4_prophecy', end, 'hold')
    a.scale('blood', [(0, SHOWN), (end, SHOWN)], 'lin')
    A = Arms(a)
    THUMB = ([-148, 0, 42], 1.55, 0)
    HELD = ([-50, 0, 90], 1.4, 2)
    A.at(0, ([-10, 0, 20], 1, 0), ([-10, 0, -20], 1, 0)).both(.8, BEHIND).both(stop + .1, BEHIND).both(hop - .3, ([14, 0, 30], 1, 0)).both(hop + .2, ([18, 0, 46], 1.1, 0), 'easeOutQuad').both(sat + .1, ([-2, 0, 40], 1, 0)).both(sat + .7, SAT)
    A.at(line - .15, SAT).at(line + .5, THUMB, ease='easeOutBack').at(line + 2.9, ([-144, 0, 44], 1.55, 0)).at(line + 3.8, SAT)
    A.at(out - .25, SAT).at(out + .35, ([44, -30, 14], 1.15, 0)).at(out + 1.05, HELD).at(cp + 2.9, HELD).at(cp + 3.8, ([-62, 0, 62], 1.3, 3)).at(you - .12, ([-58, 0, 66], 1.25, 3)).at(you + .16, ([-92, 0, 58], 1.75, 5), ease='easeOutBack').at(away - .3, ([-90, 0, 60], 1.7, 5)).at(away + .5, SAT)
    A.at(end - .05, None, A.m(SAT))
    A.done(end)
    a.rot('torso', [(0, [0, 0, 0]), (go + .6, [7, 0, 0], IO), (stop - .3, [6, 0, 0]), (stop + .4, [0, 0, 0], IO), (hop - .3, [2, 0, 0]), (hop - .06, [13, 0, 0], IO), (hop + .22, [-8, 0, 0], 'easeOutQuad'), (sat + .08, [16, 0, 0], 'easeOutQuad'), (sat + .7, [3, 0, 0], IO),
                    # the breath he has been holding for a very long time
                    (sat + 1.2, [-3, 0, 0], IO), (sat + 2.0, [9, 0, 0], IO), (line - .1, [8, 0, 0]), (line + .5, [4, -5, -3], IO), (line + 2.8, [5, -5, -3]), (line + 3.8, [7, 0, 0], IO), (once + .1, [8, 0, 0]), (once + 1.0, [11, 0, 1], IO),
                    (out - .1, [9, 0, 0], IO), (out + .4, [4, -4, 0], IO), (out + 1.1, [9, 6, 0], IO), (cp + 1.4, [8, 6, 0]), (cp + 2.9, [3, 0, 0], IO), (cp + 4.0, [-2, 0, 3], IO), (you - .12, [-4, 0, 4]), (you + .16, [13, 0, -3], 'easeOutBack'), (away - .4, [11, 0, -3]), (end, [7, 0, 0], IO)], 'lin')
    squash(a, end, [(sat, .10)])
    legs, low = stroll(a, ((go, stop),), end, keep=False)
    seat(legs, low, down=(hop, sat))
    settle_legs(a, legs, low, end)
    still_brows(a)
    return a


@clean()
def b_p4_throne():
    """BossState.P4_THRONE (boss/TaleScene moves and turns him). On the edge of the stage: "I have seen this before, you know..."; one hand opened on "saw a god", and left lying
    open on his knee; both of them while his friend gives it all away, and shut on "they took everything" (p4.took). He looks at the sand a while; then off the edge of it,
    both hands (p4.up, p4.landed), and up to all of his height: "I will not make his mistake.", coming to you (p4.go2). One finger, on "take it from me". The moon (p4.moon);
    its light (p4.moonlit) on the back of him: "After all this time..."; "Ha...": round to it, and his hand comes home to his heart."""
    moct, gates, took, up, landed, mistake, go, stop, moon, lit, proph, luna, end = (beat('p4.' + n, d) for n, d in (
        ('moctezuma', 18), ('gates', 251), ('took', 341), ('up', 400), ('landed', 409), ('mistake', 433), ('go2', 467), ('stop2', 533), ('moon', 617), ('moonlit', 721), ('prophecy', 765), ('lunaknows', 857), ('throne_end', 949)))
    a = B('p4_throne', end, 'hold')
    a.scale('blood', [(0, SHOWN), (end, SHOWN)], 'lin')
    A = Arms(a)
    god_ = moct + 6.6
    GIVEN, SHUT = ([-46, 6, 34], 1.05, 0), ([-30, 0, 30], .95, 0)
    A.both(0, SAT).at(moct + 2.0, SAT).at(moct + 2.7, A.OPEN).at(moct + 4.0, A.OPEN).at(moct + 4.8, SAT).at(god_ - .2, SAT, A.m(SAT)).at(god_ + .6, A.OPEN).at(gates - .9, A.OPEN)
    A.at(gates - .1, None, A.m(SAT)).both(gates + 1.0, GIVEN).both(took - .05, GIVEN).both(took + .45, SHUT).both(took + 1.3, SHUT).both(took + 2.0, SAT)
    A.both(up - .3, SAT).both(up - .05, ([10, 0, 30], .95, 0)).both(up + .2, ([16, 0, 44], 1.15, 0), 'easeOutQuad').both(landed + .1, ([-6, 0, 38], 1, 0)).both(landed + .7, A.REST)
    A.both(mistake + 6.2, A.REST).at(mistake + 6.7, A.YOU).at(moon - .1, A.YOU).at(moon + .7, A.REST)
    A.both(lit + .1, A.REST).both(lit + 1.6, ([-16, 0, 34], 1.05, 0)).both(luna - .1, ([-16, 0, 34], 1.05, 0)).at(luna + .9, A.REST).at(luna + 1.2, None, A.m(A.REST)).at(luna + 1.9, (SCAR_R, 1.3, 4))
    A.done(end)
    a.rot('torso', [(0, [7, 0, 0]), (moct + 1.6, [5, 3, 0], IO), (moct + 3.4, [2, -3, 2], IO), (god_, [6, 3, 0], IO), (god_ + 1.4, [-3, 4, 0], IO), (gates - .4, [5, 0, 0], IO), (gates + 1.2, [1, 0, 0], IO), (took - .1, [2, 0, 0]),
                    (took + .5, [12, 0, 0], IO), (took + 1.8, [16, 0, 0], IO), (up - .35, [15, 0, 0]), (up - .02, [20, 0, 0], IO), (up + .25, [4, 0, 0], 'easeOutQuad'), (landed + .1, [17, 0, 0], 'easeOutQuad'), (landed + .95, [-2, 0, 0], IO),
                    (mistake + .2, [0, 0, 0], IO), (go + .5, [4, 0, 0], IO), (stop - .2, [4, 0, 0]), (stop + .4, [0, 0, 0], IO), (mistake + 6.1, [-1, 0, 0]), (mistake + 6.8, [6, 0, 0], IO), (moon - .1, [6, 0, 0]), (moon + 1.0, [0, 0, 0], IO), (moon + 2.6, [-2, 3, 1], IO), (moon + 3.6, [-4, -4, -1], IO), (moon + 4.6, [-1, -2, 0], IO),
                    (lit - .1, [1, 0, 0]), (lit + .5, [-3, 0, 0], IO), (proph + .4, [-4, 0, 0], IO), (proph + 1.4, [-5, 0, 2], IO), (proph + 3.0, [2, 0, 0], IO), (luna - .1, [2, 0, 0]), (luna + .12, [5, 0, 0], IO), (luna + .3, [1, 0, 2], IO), (luna + 1.1, [-20, 0, 0], IO), (end, [-22, 0, 3], IO)], 'lin')
    squash(a, end, [(landed, .11)])
    legs, low = {1: [], -1: []}, []
    seat(legs, low, up=(up, landed))
    l2, w2 = stroll(a, ((go, stop),), end, keep=False)
    for g in (1, -1):
        legs[g] += l2[g][1:]
    low += w2[1:]
    settle_legs(a, legs, low, end)
    still_brows(a)
    a.sound(round(luna, 2), 'chuckle')
    return a


def b_d_ouroboros():
    """2.0 s loop (BossState.P4_OUROBOROS). High over the middle, calling his serpents round the arena: both arms out wide, the
    hammer up in one, the other hand turning as if it turned the great wheel of them, the whole of him turning slowly with it."""
    a = god(B('d_ouroboros', 2.0, True))
    a.pos('root', [(0, [0, 0, 0]), (1.0, [0, 1.6, 0]), (2.0, [0, 0, 0])])
    a.rot('root', [(0, [0, -14, 0]), (1.0, [0, 14, 0]), (2.0, [0, -14, 0])])
    a.rot('torso', [(0, [-14, 0, 6]), (1.0, [-18, 0, -6]), (2.0, [-14, 0, 6])])
    a.rot('arm_r', [(0, [-150, 0, 70]), (1.0, [-160, 0, 64]), (2.0, [-150, 0, 70])])
    stretch(a, 'arm_r', [(0, 1.4)])
    a.rot('arm_l', [(0, [-100, 0, -86]), (0.5, [-110, 30, -80]), (1.0, [-100, 0, -86]), (1.5, [-90, -30, -90]), (2.0, [-100, 0, -86])])
    stretch(a, 'arm_l', [(0, 1.6)])
    flying_legs(a, 2.0, 18)
    return a


def b_d_salsa():
    """8 beats loop (BossState.P4_PISTA, P4_SALSA). Salsa: the basic on 1-2-3, held on 4, then the other foot on 5-6-7, held
    on 8; the hips swinging the other way to each step (Cuban motion), the shoulders rolling, the left arm out in the frame, the
    right styling up over his head; on 8 a quick turn of the hand. Every beat a little drop of the knees."""
    L = round(P4_BEAT * 8, 3)
    b = lambda i: round(P4_BEAT * i, 3)
    a = B('d_salsa', L, True)
    a.scale('body', [(0, [1.04, 1.03, 1.04])], 'lin')
    a.pos('root', sorted([(b(i + 0.5), [0, 0, 0]) for i in range(8)] + [(b(i), [0, -1.0, 0]) for i in range(8)] + [(L, [0, -1.0, 0])],
                         key=lambda k: k[0]), 'lin')
    a.rot('leg_r', [(0, [0, 0, 6]), (b(1), [-34, 0, 6], 'easeOutQuad'), (b(2), [0, 0, 6], 'easeInOutSine'), (b(3), [6, 0, 6]), (b(4), [0, 0, 6]),
                    (b(5), [20, 0, 6], 'easeOutQuad'), (b(6), [0, 0, 6]), (L, [0, 0, 6])], 'lin')
    a.rot('leg_l', [(0, [0, 0, -6]), (b(1), [14, 0, -6]), (b(2), [0, 0, -6]), (b(4), [0, 0, -6]), (b(5), [-34, 0, -6], 'easeOutQuad'),
                    (b(6), [0, 0, -6], 'easeInOutSine'), (b(7), [6, 0, -6]), (L, [0, 0, -6])], 'lin')
    a.rot('torso', [(b(i), [-4, 10 if i % 2 == 0 else -10, 8 if i % 2 == 0 else -8], 'easeInOutSine') for i in range(8)] + [(L, [-4, 10, 8])], 'lin')
    a.rot('arm_l', [(b(i), [-84, 20 if i % 2 == 0 else 34, -54], 'easeInOutSine') for i in range(8)] + [(L, [-84, 20, -54])], 'lin')
    stretch(a, 'arm_l', [(0, 1.3)])
    a.rot('arm_r', [(0, [-150, -10, 30]), (b(2), [-160, -20, 20], 'easeInOutSine'), (b(4), [-150, -10, 30]), (b(6), [-130, -30, 46], 'easeInOutSine'),
                    (b(7.5), [-170, 20, 10], 'easeOutBack'), (L, [-150, -10, 30])], 'lin')
    stretch(a, 'arm_r', [(0, 1.3), (b(7.5), 1.5), (L, 1.3)])
    for i in (1, 2, 3, 5, 6, 7):
        a.sound(b(i), 'step')
    return a


def b_d_camino():
    """1.2 s loop (BossState.P4_CEMPASUCHIL). Over the far end of the marigold path, lobbing sugar skulls onto it: the hammer
    carried high, the left arm wound back and flung forward underhand, the hips swaying."""
    a = god(B('d_camino', 1.2, True))
    a.pos('root', [(0, [0, 0, 0]), (0.5, [0, 1.4, 0]), (1.2, [0, 0, 0])])
    a.rot('arm_r', [(0, HAM_CARRY), (0.6, [-158, 8, 44]), (1.2, HAM_CARRY)])
    stretch(a, 'arm_r', [(0, 1.1)])
    a.rot('arm_l', [(0, [30, 10, -30]), (0.35, [50, 20, -26], 'easeInQuad'), (0.55, [-110, -10, -20], 'easeOutExpo'), (0.8, [-90, 0, -30]),
                    (1.2, [30, 10, -30], 'easeInOutSine')], 'lin')
    stretch(a, 'arm_l', [(0, 1.2), (0.55, 1.6), (1.2, 1.2)])
    a.rot('torso', [(0, [-6, 10, 4]), (0.55, [-14, -12, -4], 'easeOutExpo'), (1.2, [-6, 10, 4])], 'lin')
    flying_legs(a, 1.2, 16)
    return a


def b_d_castillo():
    """4 beats loop (BossState.P4_CASTILLO). On top of his castillo of fireworks, the showman: fists pumped up on 1 and 3,
    the hammer and the other hand flung open to the sky on 2 and 4, the hips rolling, the stands his."""
    L = round(P4_BEAT * 4, 3)
    b = lambda i: round(P4_BEAT * i, 3)
    a = god(B('d_castillo', L, True))
    a.rot('arm_r', [(0, [-176, 0, 18]), (b(1), [-150, 0, 60], 'easeOutBack'), (b(2), [-176, 0, 18], 'easeOutBack'), (b(3), [-150, 0, 60], 'easeOutBack'),
                    (L, [-176, 0, 18])], 'lin')
    stretch(a, 'arm_r', [(0, 1.6), (b(1), 1.4), (b(2), 1.6), (b(3), 1.4), (L, 1.6)])
    a.rot('arm_l', [(0, [-150, 0, -60]), (b(1), [-176, 0, -18], 'easeOutBack'), (b(2), [-150, 0, -60], 'easeOutBack'), (b(3), [-176, 0, -18], 'easeOutBack'),
                    (L, [-150, 0, -60])], 'lin')
    stretch(a, 'arm_l', [(0, 1.4), (b(1), 1.6), (b(2), 1.4), (b(3), 1.6), (L, 1.4)])
    a.rot('torso', [(b(i), [-14, 12 if i % 2 == 0 else -12, 6 if i % 2 == 0 else -6], 'easeInOutSine') for i in range(4)] + [(L, [-14, 12, 6])], 'lin')
    a.pos('root', sorted([(b(i), [0, -0.8, 0]) for i in range(4)] + [(b(i + 0.5), [0, 0.6, 0]) for i in range(4)] + [(L, [0, -0.8, 0])],
                         key=lambda k: k[0]), 'lin')
    flying_legs(a, L, 10)
    return a


def b_d_tango():
    """4 beats loop (BossState.P4_TANGO, as everyone but his partner sees it). The tango's frame: the left hand up as if holding
    yours, the right arm round your back; two slow steps forward, a quick-quick-slow back, a snap of the head on 1 and 3."""
    L = round(P4_BEAT * 4, 3)
    b = lambda i: round(P4_BEAT * i, 3)
    a = B('d_tango', L, True)
    a.scale('body', [(0, [1.04, 1.03, 1.04])], 'lin')
    a.rot('arm_l', [(0, [-128, 0, -34])], 'lin')
    stretch(a, 'arm_l', [(0, 1.35)])
    a.rot('arm_r', [(0, [-74, 34, 18])], 'lin')
    stretch(a, 'arm_r', [(0, 1.3)])
    a.rot('leg_r', [(0, [0, 0, 6]), (b(0.5), [-36, 0, 6], 'easeOutQuad'), (b(1), [0, 0, 6]), (b(2), [20, 0, 6], 'easeOutQuad'), (b(2.5), [0, 0, 6]),
                    (b(3), [24, 0, 6]), (L, [0, 0, 6])], 'lin')
    a.rot('leg_l', [(0, [0, 0, -6]), (b(1), [0, 0, -6]), (b(1.5), [-36, 0, -6], 'easeOutQuad'), (b(2), [0, 0, -6]), (b(2.25), [20, 0, -6]),
                    (b(2.75), [0, 0, -6]), (L, [0, 0, -6])], 'lin')
    a.rot('torso', [(0, [-8, 14, 0]), (b(0.15), [-8, -16, 0], 'easeOutExpo'), (b(2), [-8, -16, 0]), (b(2.15), [-8, 14, 0], 'easeOutExpo'), (L, [-8, 14, 0])], 'lin')
    a.pos('root', [(0, [0, 0, 0]), (b(1), [0, -0.8, 0]), (b(2), [0, 0, 0]), (b(3), [0, -0.8, 0]), (L, [0, 0, 0])], 'lin')
    return a


def b_d_tango_win():
    """3.0 s (BossState.P4_TANGO_WIN, 60 t). He won the dance: he leans over you in a dip (0.3-1.4), a long look, a smile; and
    lets go (1.5), straightening, a hand smoothing his hat brim, the other open: and that is how a guardian dances."""
    a = B('d_tango_win', 3.0, 'hold')
    a.rot('torso', [(0, [-8, 0, 0]), (0.4, [38, 0, 10], 'easeOutBack'), (1.4, [36, 0, 8]), (1.6, [-6, 0, 0], 'easeOutQuad'), (3.0, [-10, 0, 0])], 'lin')
    a.rot('arm_r', [(0, [-74, 34, 18]), (0.4, [-40, 30, 20], 'easeOutBack'), (1.4, [-40, 30, 20]), (1.55, [-10, -40, 60], 'easeOutExpo'),
                    (2.2, [-150, -20, 20], 'easeInOutSine'), (3.0, [-150, -20, 20])], 'lin')
    stretch(a, 'arm_r', [(0, 1.3), (0.4, 1.5), (1.55, 1.2), (2.2, 1.5), (3.0, 1.5)])
    a.rot('arm_l', [(0, [-128, 0, -34]), (0.4, [-60, 0, -40], 'easeOutBack'), (1.4, [-60, 0, -40]), (1.6, [-70, 0, -60], 'easeOutQuad'), (3.0, [-60, 10, -50])], 'lin')
    stretch(a, 'arm_l', [(0, 1.35), (0.4, 1.5), (3.0, 1.3)])
    a.rot('leg_r', [(0, [0, 0, 6]), (0.4, [-40, 0, 8], 'easeOutBack'), (1.4, [-40, 0, 8]), (1.6, [0, 0, 6]), (3.0, [0, 0, 6])], 'lin')
    a.sound(0.4, 'whoosh').sound(1.55, 'slam')
    return a


def b_d_tango_lose():
    """5.5 s (BossState.P4_TANGO_LOSE, 110 t). You out-danced him: he staggers back dizzy, swaying round in a little circle,
    a hand to his skull, the other groping for balance; a wobble at the knees; he shakes it off at the end."""
    a = B('d_tango_lose', 5.5, 'hold')
    sway = [(round(0.3 + 0.5 * i, 2), [10 * math.sin(i * 1.3), 0, 14 * math.cos(i * 1.3)]) for i in range(10)]
    a.rot('torso', [(0, [0, 0, 0])] + sway + [(5.5, [0, 0, 0], 'easeInOutSine')], 'lin')
    a.rot('arm_r', [(0, [-74, 34, 18]), (0.4, [-150, -50, 0], 'easeOutBack'), (4.8, [-150, -50, 0]), (5.5, [-24, 0, 18], 'easeInOutSine')], 'lin')
    stretch(a, 'arm_r', [(0, 1.3), (0.4, 1.2), (5.5, 1)])
    a.rot('arm_l', [(0, [-128, 0, -34])] + [(round(0.4 + 0.45 * i, 2), [-60 - 20 * (i % 2), 0, -70 + 20 * (i % 2)]) for i in range(10)]
          + [(5.5, [-24, 0, -18], 'easeInOutSine')], 'lin')
    a.rot('leg_r', [(round(0.3 + 0.5 * i, 2), [14 * math.sin(i * 1.7), 0, 10]) for i in range(10)] + [(5.5, [0, 0, 6])], 'lin')
    a.rot('leg_l', [(round(0.3 + 0.5 * i, 2), [-14 * math.sin(i * 1.7), 0, -10]) for i in range(10)] + [(5.5, [0, 0, -6])], 'lin')
    a.pos('root', [(round(0.3 + 0.5 * i, 2), [0, -1.4 if i % 2 else -0.4, 0]) for i in range(10)] + [(5.5, [0, 0, 0])], 'lin')
    pained(a, 0.3, 4.8)
    return a


PHASE_FOUR = [b_p4_fall, b_p4_riseup, b_p4_ignis, b_p4_prophecy, b_p4_throne, b_p4_brethren, b_p4_souls, b_p4_halfbaked, b_p4_bow, b_p4_watch,
              b_p4_talking, b_p4_walk, b_p4_honor, b_p4_muchachas, b_p4_goodtime, b_p5_fall, b_p5_you, b_p5_goodbye, b_p5_loose, b_p5_throne, b_p5_farewell, b_p6_open, b_p6_host, b_p6_cook, b_p6_serve, b_p6_greet, b_stall_idle, b_stall_order, b_stall_got, b_stall_cook, b_stall_plate, b_stall_serve, b_stall_shut, b_stall_open, b_d_serpientes, b_d_flechas,
              b_d_fly, b_d_martillo, b_d_gigante, b_d_grieta, b_d_petalos, b_d_conduct, b_d_danza, b_d_tzompantli, b_d_luna,
              b_d_ouroboros, b_d_salsa, b_d_camino, b_d_castillo, b_d_tango, b_d_tango_win, b_d_tango_lose, b_d_rage, b_d_juicio]


ASCENDED_MOVES = [b_a_fly, b_a_combo, b_a_comet, b_a_comet_land, b_a_laser, b_a_solar, b_a_conduct, b_a_duel_fly, b_a_shred,
                  b_a_duel_smash, b_a_duel_shame, b_a_pinata, b_a_braziers, b_a_nova, b_a_spent, b_qte_hold_crush, b_qte_fail_crush,
                  b_sol_r_w, b_sol_r, b_sol_l_w, b_sol_l, b_sol_spin_w, b_sol_spin, b_sol_down_w, b_sol_down, b_p3_zapateado, b_p3_lucha, b_p3_lucha_codo, b_p3_latigo, b_p3_piedra, b_p3_soles, b_p3_nopal, b_p3_martillazo, b_a_sombrero, b_a_volcan, b_a_calaveras, b_a_pinata_swing]


PHASE_THREE = [b_p3_knockback, b_p3_glare, b_p3_glare_hold, b_p3_stalk, b_p3_snatch, b_p3_return, b_p3_blackout,
               b_p3_serenade, b_p3_verdict, b_p3_toss, b_p3_dance, b_p3_to_car, b_p3_crush, b_p3_showcar, b_p3_go, b_p3_ascend,
               b_winded]


BOSS = [b_truck, b_leap_out, b_chug, b_roar, b_weak, b_rematch, b_idle, b_walk, b_walk_keys, b_run, b_swipe, b_slam, b_breath, b_throw,
        b_drink_handle, b_enter_car, b_drive, b_exit_stumble, b_phase, b_death,
        b_swipe_overhead, b_leap, b_leap_dive, b_leap_land, b_charge_windup, b_charge, b_stagger, b_uppercut, b_air_spike,
        b_blink, b_gatling, b_dash_combo, b_van_kick, b_p2_kneel, b_p2_talk, b_p2_scream, b_p2_arrive, b_fly,
        b_p2_barrage, b_p2_meteor, b_van_throw, b_p2_dive, b_p2_season,
        b_grab_lunge, b_grab_combo] + REWORK + COLISEUM + FORM + HARDENING + PHASE_THREE + ASCENDED_MOVES + PHASE_FOUR




def write(name, fns, prefix, only=()):
    path = os.path.join(OUT_DIR, name + '.animation.json')
    data = json.load(open(path)) if only else {'format_version': '1.8.0', 'animations': {}}
    fns = [f for f in fns if not only or f.__name__[2:] in only]
    for fn in fns:
        a = fn()
        if hasattr(a, 'fought'):
            import fight_body
            fight_body.clear(a, a.name, a.length, sides=a.fought[1].pop('clear', 'rl'))
        clip = guard_brows(a.compile())
        if hasattr(a, 'fought'):
            clip = fa.combat(a.name, clip, a.fought[0], **a.fought[1])
        data['animations'][prefix + a.name] = performed(clip, a.acted[:2], a.acted[2], getattr(a, 'rig', TRUCK_RIG)) if hasattr(a, 'acted') else clip
    if name == 'papon_boss':
        fa.said(data['animations'])
    path = os.path.join(OUT_DIR, name + '.animation.json')
    with open(path, 'w', newline='\n') as f:
        json.dump(data, f, separators=(',', ':'))
    return path


if __name__ == '__main__':
    if '--only' in sys.argv:                        # python3.11 tools/gen_boss_anims.py --only p2_apology,p2_hype
        print(write('papon_boss', BOSS, 'animation.papon_boss.', sys.argv[sys.argv.index('--only') + 1].split(',')))
        sys.exit()
    print(write('gerbin', GERBIN, 'animation.gerbin.'))
    print(write('papon_boss', BOSS, 'animation.papon_boss.'))
    print('guitar poses (client/BossModel):', guitar_poses())
    print('bent guitar arms (client/BossModel BENT_*):', guitar_bent())
