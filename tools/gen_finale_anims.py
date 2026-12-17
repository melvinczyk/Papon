#!/usr/bin/env python3
"""The finale's ghost (docs/FINALE.md, Act I; finale/FinaleActorEntity + client/FinaleActorRenderer): Papon as he fought in phase
three, Ascended (papon_ascended: the golden potato, the eagle wings), come back see-through at his own ofrenda.

Writes assets/papon/animations/entity/papon_finale.animation.json (animation.papon_finale.<name>), played by the director
(finale/OfrendaScene) by name. Every animation is a gen_boss_anims B (all his props pinned away) with the wings shown and posed
(the boss shows them on a second controller; the ghost has one, so each animation keys them itself). No arm stretches: on this
rig the forearms (fore_*) only follow a stretched arm through client/BossModel.forearm, which the ghost does not run. The FINALE ticket he holds
is drawn by the renderer at his left fist while the director says he has it.

  python3 tools/gen_finale_anims.py
"""
from gen_boss_anims import B, ANGRY_R, ANGRY_L, SHOWN, wing_keys, write

READ = [-124, 36, 0]          # the ticket held up before his eyes
SAD_R = [0, 0, -16]           # brows with their inner ends up
SAD_L = [0, 0, 16]
# the wings: open and resting, half folded down his back (sad, in the van), flung wide (the scream)
OPEN = ([0, 0, 0], [0, 0, 0])
DROOP = ([0, 40, -30], [30, 30, 30])
FOLD = ([0, 70, -48], [60, 60, 60])
WIDE = ([0, -10, 20], [-4, -4, -4])


class GB(B):
    """A ghost animation: the boss's pins, and the wings shown."""


def ghost(name, length, loop, wings=None):
    a = GB(name, length, loop)
    for side in ('r', 'l'):
        a.scale('wing_' + side, [(0, SHOWN)], 'lin')
    if wings is None:
        breathe = (OPEN[0][0], OPEN[0][1] - 3, OPEN[0][2] - 5)
        wings = [(0, OPEN, None), (length / 2, (list(breathe), [2, 3, 4]), 'easeInOutSine'), (length, OPEN, 'easeInOutSine')]
    wing_keys(a, [(t, w[0], w[1], e) for t, w, e in wings])
    return a


def sad_brows(a, length, lift=1.0):
    for brow, ang in (('brow_r', SAD_R), ('brow_l', SAD_L)):
        a.pos(brow, [(0, [0, 0.6 * lift, 0]), (length, [0, 0.6 * lift, 0])], 'lin')
        a.rot(brow, [(0, ang), (length, ang)], 'lin')


def g_rise():
    """3.0 s. He pushes out of his own photo: squeezed thin, then out and round, arms spread, as if waking."""
    a = ghost('ghost_rise', 3.0, 'hold', [(0, FOLD, None), (1.4, FOLD, None), (2.0, WIDE, 'easeOutBack'), (3.0, OPEN, 'easeInOutSine')])
    a.scale('root', [(0, [0.15, 0.6, 0.15]), (1.2, [0.7, 1.15, 0.7], 'easeOutQuad'), (1.8, [1.08, 0.94, 1.08], 'easeOutBack'),
                     (2.3, [1, 1, 1]), (3.0, [1, 1, 1])], 'lin')
    for arm, s in (('arm_r', 1), ('arm_l', -1)):
        a.rot(arm, [(0, [0, 0, 4 * s]), (1.2, [-30, 0, 60 * s], 'easeOutQuad'), (2.2, [-20, 0, 50 * s]),
                    (3.0, [0, 0, 6 * s], 'easeInOutSine')], 'lin')
    a.rot('torso', [(0, [-20, 0, 0]), (1.8, [-10, 0, 0]), (3.0, [4, 0, 0], 'easeInOutSine')], 'lin')
    for brow in ('brow_r', 'brow_l'):
        a.pos(brow, [(0, [0, 1.6, 0]), (2.0, [0, 1.2, 0]), (3.0, [0, 0.2, 0])], 'lin')
    a.rot('wisps', [(round(0.25 * i, 2), [0, 0, 14 if i % 2 == 0 else -14]) for i in range(13)])
    a.sound(1.8, 'gasp')
    return a


def g_hover():
    """4.0 s loop. Floating where he stands: a slow bob, arms loose."""
    a = ghost('ghost_hover', 4.0, True)
    a.pos('root', [(0, [0, 0, 0]), (2.0, [0, 1.2, 0], 'easeInOutSine'), (4.0, [0, 0, 0], 'easeInOutSine')], 'lin')
    a.rot('arm_r', [(0, [0, 0, 6]), (2.0, [-4, 0, 9]), (4.0, [0, 0, 6])])
    a.rot('arm_l', [(0, [0, 0, -6]), (2.0, [-4, 0, -9]), (4.0, [0, 0, -6])])
    for leg, x in (('leg_r', 6), ('leg_l', -4)):
        a.rot(leg, [(0, [x, 0, 0]), (2.0, [x - 6, 0, 0]), (4.0, [x, 0, 0])])
    return a


def g_pickup():
    """2.5 s. He bends to the altar, his hand goes through the ticket and comes up holding its ghost."""
    a = ghost('ghost_pickup', 2.5, 'hold')
    a.rot('torso', [(0, [0, 0, 0]), (0.8, [34, 0, 0], 'easeInOutSine'), (1.2, [34, 0, 0]), (2.0, [2, 0, 0], 'easeInOutSine'),
                    (2.5, [0, 0, 0])], 'lin')
    a.rot('arm_l', [(0, [0, 0, -4]), (0.8, [-56, 12, 0], 'easeInOutSine'), (1.1, [-60, 12, 0]), (2.0, [-104, 28, 0], 'easeInOutSine'),
                    (2.5, [-106, 28, 0])], 'lin')
    a.rot('arm_r', [(0, [0, 0, 4]), (0.8, [-10, 0, 14]), (2.5, [0, 0, 6])])
    for brow in ('brow_r', 'brow_l'):
        a.pos(brow, [(0, [0, 0, 0]), (1.2, [0, 0.8, 0]), (2.5, [0, 0.6, 0])])
    return a


def g_read():
    """3.0 s, held. He brings it to his eyes and reads; the brows climb as it sinks in."""
    a = ghost('ghost_read', 3.0, 'hold')
    a.rot('arm_l', [(0, [-106, 28, 0]), (0.6, READ, 'easeInOutSine')] +
          [(round(0.8 + 0.2 * i, 2), [READ[0] + (1.5 if i % 2 else -1.5), READ[1], READ[2]]) for i in range(12)], 'lin')
    a.rot('torso', [(0, [0, 0, 0]), (0.6, [10, 0, 0], 'easeInOutSine'), (2.0, [14, 0, 0]), (3.0, [16, 0, 0])], 'lin')
    a.rot('arm_r', [(0, [0, 0, 6]), (3.0, [-6, 0, 8])])
    for brow, s in (('brow_r', 1), ('brow_l', -1)):
        a.pos(brow, [(0, [0, 0.4, 0]), (0.8, [0, 0.2, 0]), (1.8, [0, 0.9, 0]), (2.6, [0, 1.6, 0], 'easeOutQuad'), (3.0, [0, 1.7, 0])], 'lin')
        a.rot(brow, [(0, [0, 0, 0]), (1.2, [0, 0, 6 * s]), (2.6, [0, 0, -12 * s]), (3.0, [0, 0, -12 * s])], 'lin')
    a.scale('body', [(0, [1, 1, 1]), (2.4, [1, 1, 1]), (3.0, [0.96, 1.05, 0.96], 'easeOutQuad')], 'lin')
    return a


def g_shock():
    """2.0 s, held. "The ending credits?!": he jolts back, the ticket shoved out at arm's length, then pulled in again."""
    a = ghost('ghost_shock', 2.0, 'hold')
    a.rot('arm_l', [(0, READ), (0.15, [-90, 20, 0], 'easeOutQuad'), (1.2, [-92, 20, 0]), (1.6, READ, 'easeInOutSine'), (2.0, READ)], 'lin')
    a.rot('arm_r', [(0, [-6, 0, 8]), (0.15, [-150, -20, 30], 'easeOutBack'), (1.4, [-150, -20, 30]), (1.9, [-30, 0, 20], 'easeInOutSine'),
                    (2.0, [-30, 0, 20])], 'lin')
    a.rot('torso', [(0, [16, 0, 0]), (0.15, [-22, 0, 0], 'easeOutQuad'), (1.4, [-18, 0, 0]), (2.0, [6, 0, 0], 'easeInOutSine')], 'lin')
    a.scale('body', [(0, [0.96, 1.05, 0.96]), (0.15, [0.86, 1.22, 0.86], 'easeOutBack'), (1.4, [0.9, 1.16, 0.9]), (2.0, [1, 1.02, 1])], 'lin')
    for brow, s in (('brow_r', 1), ('brow_l', -1)):
        a.pos(brow, [(0, [0, 1.7, 0]), (0.15, [0, 2.6, 0], 'easeOutBack'), (2.0, [0, 2.2, 0])], 'lin')
        a.rot(brow, [(0, [0, 0, -12 * s]), (0.15, [0, 0, -20 * s]), (2.0, [0, 0, -16 * s])], 'lin')
    a.rot('wisps', [(0, [0, 0, 0]), (0.15, [0, 0, 34]), (0.3, [0, 0, -30]), (0.45, [0, 0, 24]), (0.7, [0, 0, 0])])
    a.sound(0.1, 'gasp')
    return a


def g_scream():
    """2.6 s, held. "...WITHOUT ME?!": he swells, shaking, both fists to the sky (the ticket crushed in one), and screams."""
    a = ghost('ghost_scream', 2.6, 'hold', [(0, OPEN, None), (0.5, DROOP, 'easeInOutSine'), (0.75, WIDE, 'easeOutBack'), (2.6, WIDE, None)])
    for arm, s in (('arm_r', 1), ('arm_l', -1)):
        a.rot(arm, [(0, [-90 if s < 0 else -30, 20 * -s if s < 0 else 0, 20 * s]), (0.5, [-40, 0, 30 * s], 'easeInOutSine'),
                    (0.75, [-170, 0, 34 * s], 'easeOutBack')]
              + [(round(0.85 + 0.1 * i, 2), [-170 + (4 if i % 2 else -4), 0, 34 * s]) for i in range(14)]
              + [(2.6, [-160, 0, 30 * s])], 'lin')
    a.rot('torso', [(0, [6, 0, 0]), (0.5, [16, 0, 0], 'easeInOutSine'), (0.75, [-30, 0, 0], 'easeOutExpo')]
          + [(round(0.85 + 0.1 * i, 2), [-30, 0, 3 if i % 2 else -3]) for i in range(14)] + [(2.6, [-24, 0, 0])], 'lin')
    a.scale('body', [(0, [1, 1, 1]), (0.5, [1.1, 0.88, 1.1], 'easeInOutSine'), (0.75, [0.88, 1.3, 0.88], 'easeOutExpo')]
            + [(round(0.85 + 0.08 * i, 2), [0.9, 1.26, 0.9] if i % 2 else [0.86, 1.32, 0.86]) for i in range(18)]
            + [(2.6, [0.94, 1.12, 0.94])], 'lin')
    for brow, ang in (('brow_r', ANGRY_R), ('brow_l', ANGRY_L)):
        a.pos(brow, [(0, [0, 2.0, 0]), (0.5, [0, 0, 0]), (0.75, [0, -1.2, 0]), (2.6, [0, -1.0, 0])], 'lin')
        a.rot(brow, [(0, [0, 0, 0]), (0.75, [0, 0, ang[2] * 1.6]), (2.6, [0, 0, ang[2] * 1.4])], 'lin')
    a.rot('wisps', [(round(0.75 + 0.08 * i, 2), [0, 0, 30 if i % 2 == 0 else -30]) for i in range(20)])
    return a


def g_lookup():
    """3.5 s, held. He looks up for his moon: the head back, arms down, the crushed ticket hanging from one hand."""
    a = ghost('ghost_lookup', 3.5, 'hold', [(0, WIDE, None), (1.2, DROOP, 'easeInOutSine'), (3.5, DROOP, None)])
    a.rot('torso', [(0, [-24, 0, 0]), (1.2, [-34, 0, 0], 'easeInOutSine'), (2.4, [-36, 0, 6]), (3.5, [-34, 0, -4])], 'lin')
    a.rot('arm_r', [(0, [-160, 0, 30]), (0.9, [-6, 0, 10], 'easeInOutSine'), (3.5, [0, 0, 8])], 'lin')
    a.rot('arm_l', [(0, [-160, 0, -30]), (0.9, [-10, 0, -8], 'easeInOutSine'), (3.5, [-4, 0, -6])], 'lin')
    a.scale('body', [(0, [0.94, 1.12, 0.94]), (1.0, [1, 1, 1]), (3.5, [1.02, 0.98, 1.02])], 'lin')
    for brow in ('brow_r', 'brow_l'):
        a.pos(brow, [(0, [0, 0, 0]), (1.0, [0, 1.0, 0]), (3.5, [0, 0.8, 0])], 'lin')
    sad_brows(a, 3.5, 0)
    return a


def g_fret():
    """0.7 s loop. Hurrying about, fretting: quick steps, hands wringing."""
    a = ghost('ghost_fret', 0.7, True, [(0, DROOP, None), (0.35, ([0, 34, -24], [26, 26, 26]), None), (0.7, DROOP, None)])
    a.rot('leg_r', [(0, [28, 0, 0]), (0.35, [-28, 0, 0]), (0.7, [28, 0, 0])])
    a.rot('leg_l', [(0, [-28, 0, 0]), (0.35, [28, 0, 0]), (0.7, [-28, 0, 0])])
    a.rot('arm_r', [(0, [-56, -30, 0]), (0.175, [-64, -38, 0]), (0.35, [-56, -30, 0]), (0.525, [-64, -38, 0]), (0.7, [-56, -30, 0])])
    a.rot('arm_l', [(0, [-56, 30, 0]), (0.175, [-64, 38, 0]), (0.35, [-56, 30, 0]), (0.525, [-64, 38, 0]), (0.7, [-56, 30, 0])])
    a.rot('torso', [(0, [12, 5, 0]), (0.35, [12, -5, 0]), (0.7, [12, 5, 0])])
    a.pos('root', [(0, [0, 0, 0]), (0.175, [0, 1.0, 0]), (0.35, [0, 0, 0]), (0.525, [0, 1.0, 0]), (0.7, [0, 0, 0])])
    sad_brows(a, 0.7, 1.4)
    return a


def g_pockets():
    """1.6 s loop. Patting himself down for the keys: hips, chest, apron, turning this way and that."""
    a = ghost('ghost_pockets', 1.6, True, [(0, DROOP, None), (1.6, DROOP, None)])
    a.rot('arm_r', [(0, [-14, -20, 8]), (0.2, [-8, -24, 4]), (0.4, [-14, -20, 8]), (0.6, [-60, -50, 0]), (0.8, [-52, -46, 0]),
                    (1.0, [-14, -20, 8]), (1.2, [-8, -24, 4]), (1.6, [-14, -20, 8])])
    a.rot('arm_l', [(0, [-8, 24, -4]), (0.4, [-8, 24, -4]), (0.6, [-14, 20, -8]), (0.8, [-8, 24, -4]), (1.0, [-14, 20, -8]),
                    (1.2, [-60, 50, 0]), (1.4, [-52, 46, 0]), (1.6, [-8, 24, -4])])
    a.rot('torso', [(0, [10, 14, 0]), (0.8, [16, -14, 0]), (1.6, [10, 14, 0])])
    a.rot('root', [(0, [0, 10, 0]), (0.8, [0, -10, 0]), (1.6, [0, 10, 0])])
    sad_brows(a, 1.6, 1.2)
    a.sound(0.2, 'pat').sound(0.7, 'pat').sound(1.2, 'pat')
    return a


def g_remember():
    """2.5 s, held. He stops dead. A finger up: oh. He gave it to them. A small smile, a little nod."""
    a = ghost('ghost_remember', 2.5, 'hold', [(0, DROOP, None), (0.6, OPEN, 'easeOutBack'), (2.5, OPEN, None)])
    a.rot('arm_r', [(0, [-14, -20, 8]), (0.5, [-14, -20, 8]), (0.8, [-130, -30, 10], 'easeOutBack'), (1.6, [-130, -30, 10]),
                    (2.1, [-6, 0, 6], 'easeInOutSine'), (2.5, [-6, 0, 6])], 'lin')
    a.rot('arm_l', [(0, [-8, 24, -4]), (0.6, [0, 0, -6], 'easeInOutSine'), (2.5, [0, 0, -6])], 'lin')
    a.rot('torso', [(0, [10, 0, 0]), (0.5, [0, 0, 0], 'easeOutQuad'), (1.7, [0, 0, 0]), (1.9, [10, 0, 0]), (2.1, [0, 0, 0]),
                    (2.5, [2, 0, 0])], 'lin')
    a.rot('root', [(0, [0, 0, 0]), (2.5, [0, 0, 0])], 'lin')
    for brow in ('brow_r', 'brow_l'):
        a.pos(brow, [(0, [0, 0.6, 0]), (0.5, [0, 1.8, 0], 'easeOutBack'), (1.5, [0, 1.6, 0]), (2.0, [0, 0.4, 0], 'easeInOutSine'),
                     (2.5, [0, 0.4, 0])], 'lin')
        a.rot(brow, [(0, [0, 0, 0]), (2.5, [0, 0, 0])], 'lin')
    return a


def g_sigh():
    """4.0 s loop. Looking at the old van: shoulders down, a long sigh, a slow shake of the head."""
    a = ghost('ghost_sigh', 4.0, True, [(0, DROOP, None), (2.6, ([0, 46, -36], [34, 34, 34]), 'easeInOutSine'), (4.0, DROOP, 'easeInOutSine')])
    a.scale('body', [(0, [1.04, 0.95, 1.04]), (1.4, [1.0, 1.02, 1.0], 'easeInOutSine'), (2.6, [1.08, 0.9, 1.08], 'easeInOutSine'),
                     (4.0, [1.04, 0.95, 1.04])], 'lin')
    a.rot('torso', [(0, [12, 0, 0]), (2.6, [18, 0, 0]), (3.0, [18, 8, 0]), (3.4, [18, -8, 0]), (4.0, [12, 0, 0])])
    a.rot('arm_r', [(0, [0, 0, 2]), (2.6, [4, 0, 1]), (4.0, [0, 0, 2])])
    a.rot('arm_l', [(0, [0, 0, -2]), (2.6, [4, 0, -1]), (4.0, [0, 0, -2])])
    sad_brows(a, 4.0, 0.2)
    return a


def g_bow():
    """3.4 s, held. Out of habit, the showman: wings flared, a flourish of the right hand, a deep bow with the left on his heart,
    then up, chin high, arms spread to his public ("Gracias, gracias. You are TOO kind." from 0.7 s)."""
    a = ghost('ghost_bow', 3.4, 'hold', [(0, OPEN, None), (0.5, WIDE, 'easeOutBack'), (1.2, ([0, 24, -12], [14, 14, 14]), 'easeInOutSine'),
                                         (1.8, ([0, 24, -12], [14, 14, 14]), None), (2.3, WIDE, 'easeOutBack'), (3.4, WIDE, None)])
    a.rot('arm_r', [(0, [0, 0, 6]), (0.5, [-96, 0, 82], 'easeOutBack'), (1.0, [-44, -60, 0], 'easeInOutSine'), (1.8, [-44, -60, 0]),
                    (2.3, [-150, 0, 52], 'easeOutBack'), (2.8, [-156, 0, 58]), (3.4, [-150, 0, 52], 'easeInOutSine')], 'lin')
    a.rot('arm_l', [(0, [0, 0, -6]), (0.5, [-62, 42, 0], 'easeInOutSine'), (1.0, [24, 0, -10], 'easeInOutSine'), (1.8, [24, 0, -10]),
                    (2.3, [-126, 0, -62], 'easeOutBack'), (2.8, [-130, 0, -66]), (3.4, [-126, 0, -62], 'easeInOutSine')], 'lin')
    a.rot('torso', [(0, [0, 0, 0]), (0.5, [-8, 0, 0], 'easeOutQuad'), (1.2, [50, 0, 0], 'easeInOutSine'), (1.8, [50, 0, 0]),
                    (2.3, [-12, 0, 4], 'easeOutBack'), (3.4, [-8, 0, 6], 'easeInOutSine')], 'lin')
    a.rot('leg_l', [(0, [0, 0, 0]), (1.2, [24, 0, 0], 'easeInOutSine'), (1.8, [24, 0, 0]), (2.3, [0, 0, 0]), (3.4, [0, 0, 0])], 'lin')
    a.rot('leg_r', [(0, [0, 0, 0]), (1.2, [-10, 0, 0], 'easeInOutSine'), (1.8, [-10, 0, 0]), (2.3, [0, 0, 0]), (3.4, [0, 0, 0])], 'lin')
    a.pos('root', [(0, [0, 0, 0]), (1.2, [0, -1.0, 0], 'easeInOutSine'), (2.3, [0, 1.6, 0], 'easeOutBack'), (3.4, [0, 1.2, 0])], 'lin')
    a.scale('body', [(0, [1, 1, 1]), (2.2, [1, 1, 1]), (2.4, [1.07, 1.05, 1.07], 'easeOutBack'), (3.4, [1.05, 1.04, 1.05])], 'lin')
    for brow, lift in (('brow_r', 1.6), ('brow_l', 0.2)):
        a.pos(brow, [(0, [0, 0.6, 0]), (1.2, [0, 0, 0]), (2.3, [0, lift, 0], 'easeOutBack'), (3.4, [0, lift, 0])], 'lin')
        a.rot(brow, [(0, [0, 0, 0]), (3.4, [0, 0, 0])], 'lin')
    return a


def g_call():
    """3.0 s, held. After them, both arms out: "Where are you GOING?", then thrown open to present himself: "The show is HERE!"."""
    a = ghost('ghost_call', 3.0, 'hold', [(0, WIDE, None), (0.4, ([0, 10, 0], [6, 6, 6]), 'easeInOutSine'), (1.4, WIDE, 'easeOutBack'),
                                          (3.0, WIDE, None)])
    a.rot('torso', [(0, [-8, 0, 0]), (0.4, [26, 0, 0], 'easeOutQuad'), (1.2, [22, 0, 0]), (1.5, [-14, 0, 0], 'easeOutBack'), (3.0, [-10, 0, 0])], 'lin')
    a.rot('arm_r', [(0, [-30, 0, 20]), (0.4, [-84, -10, 30], 'easeOutQuad'), (1.2, [-80, -10, 34]), (1.5, [-128, 0, 74], 'easeOutBack'),
                    (2.4, [-124, 0, 70]), (3.0, [-20, 0, 40], 'easeInOutSine')], 'lin')
    a.rot('arm_l', [(0, [-30, 0, -20]), (0.4, [-84, 10, -30], 'easeOutQuad'), (1.2, [-80, 10, -34]), (1.5, [-128, 0, -74], 'easeOutBack'),
                    (2.4, [-124, 0, -70]), (3.0, [-20, 0, -40], 'easeInOutSine')], 'lin')
    a.pos('root', [(0, [0, 0, 0]), (0.4, [0, 0, -2.0], 'easeOutQuad'), (1.5, [0, 1.4, 0], 'easeOutBack'), (3.0, [0, 0.6, 0])], 'lin')
    a.scale('body', [(0, [1, 1, 1]), (1.4, [1, 1, 1]), (1.6, [1.06, 1.05, 1.06], 'easeOutBack'), (3.0, [1.02, 1.02, 1.02])], 'lin')
    for brow, ang in (('brow_r', ANGRY_R), ('brow_l', ANGRY_L)):
        a.pos(brow, [(0, [0, 1.4, 0]), (0.4, [0, 1.8, 0]), (1.5, [0, 0.4, 0]), (3.0, [0, 0.4, 0])], 'lin')
        a.rot(brow, [(0, [0, 0, 0]), (1.3, [0, 0, 0]), (1.5, ang), (3.0, ang)], 'lin')
    return a


def g_drive():
    """3.0 s loop. At the wheel of the old van, slumped: knees up, both hands on the wheel, the weight of it all."""
    tucked = ([-24, 82, -62], [84, 84, 84])
    a = ghost('ghost_drive', 3.0, True, [(0, tucked, None), (3.0, tucked, None)])
    for side in ('r', 'l'):     # folded small down his back: under the van's roof
        a.scale('wing_' + side, [(0, [0.5, 0.5, 0.5])], 'lin')
    for leg in ('leg_r', 'leg_l'):
        a.rot(leg, [(0, [-84, 0, 0]), (3.0, [-84, 0, 0])], 'lin')
    a.rot('arm_r', [(0, [-64, -16, 0]), (1.5, [-60, -16, 0]), (3.0, [-64, -16, 0])])
    a.rot('arm_l', [(0, [-64, 16, 0]), (1.5, [-60, 16, 0]), (3.0, [-64, 16, 0])])
    a.rot('torso', [(0, [16, 0, 0]), (1.5, [20, 0, 2]), (3.0, [16, 0, 0])])
    a.scale('body', [(0, [1.05, 0.94, 1.05]), (1.5, [1.08, 0.91, 1.08]), (3.0, [1.05, 0.94, 1.05])])
    sad_brows(a, 3.0, 0)
    return a


GHOST = [g_rise, g_hover, g_bow, g_pickup, g_read, g_shock, g_scream, g_call, g_lookup, g_fret, g_pockets, g_remember, g_sigh, g_drive]

if __name__ == '__main__':
    print(write('papon_finale', GHOST, 'animation.papon_finale.'))
