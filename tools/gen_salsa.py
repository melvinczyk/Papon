#!/usr/bin/env python3
"""The muchachas (phase four: "Hey! Where are the muchachas?"): skeleton Papons in salsa dresses who rise out of the floor
by the band's stage and dance to his last song (boss/SalsaDancerEntity, client/SalsaDancerRenderer).

Model `salsa_dancer` (the wkcr Papon, bone for bone, arms split by rig_hands), dressed as the muchachas of the finale's bar
(gen_finale_mourner.lady, Act IV): the tiered folklorico skirt with its ribbons (`skirt` > `skirt_2`: animations swing and flare
them), a crown of marigolds and one red rose, lashes, rosy cheeks. Turned to bone like the band of the dead (gen_muertos.turned:
the sugar-skull face, the eyes aglow), four dresses: salsa_dancer_0 Act IV's pink, _1 marigold, _2 turquoise, _3 red.

Animations (salsa_dancer.animation.json), on Persona Ideal's beat (0.47 s):
  salsa_a/_b/_c  loops of 8 counts: the forward-and-back basic, the side basic with a spin, a cross-body shimmy
  rise           2.0 s = SalsaDancerEntity.State.RISE: up out of the floor spinning, arms up, into a pose
  twirled        5.5 s = TWIRLED (in step with the boss's p4_muchachas from p4.twirl): her hand up into his, three
                 turns under it, the skirt flying out; the dip; a few steps with him
  mourn          a loop: still, head hung
  vanish         0.8 s = AWAY (El Beso de la Muerte): a spin down into the floor, arms up, the skirt flying
  kiss           1.3 s = KISS: the rose plucked out of her hair, kissed, and thrown overarm at you (leaves her hand at 0.65 s:
                 SalsaDancerEntity.KISS_THROW), a flourish after it

  python3.11 tools/gen_salsa.py
"""
import json
import os

import numpy as np
from PIL import Image

from gen_anims import guard_brows
from gen_npc_anims import Pinned
import gen_finale_mourner as lady
from gen_vendor import Model, bone, rig_hands, HAND_R, HAND_L

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
ASSETS = os.path.join(ROOT, 'src/main/resources/assets/papon')
OUT_ANIM = os.path.join(ASSETS, 'animations/entity/salsa_dancer.animation.json')

ROSE = (200, 20, 40)
WHITE = lady.RIBBONS[2]

# four of them: the cloth, and the ribbon round each tier. The first is Act IV's own; the others keep the colours these dancers had
LOOKS = [
    (lady.PINK, lady.RIBBONS),
    ((255, 150, 24), ((122, 44, 186), (226, 52, 128), WHITE)),        # marigold, purple
    ((24, 186, 178), ((255, 206, 64), (236, 46, 140), WHITE)),        # turquoise, rosa
    ((200, 24, 36), ((255, 206, 64), (28, 24, 32), WHITE)),           # red, black and gold
]


def flower_paint(color):
    def paint(p, f):
        for s in f.values():
            x0, y0, x1, y1 = (int(n) for n in s)
            cx, cy = (x0 + x1 - 1) / 2, (y0 + y1 - 1) / 2
            for x in range(x0, x1):
                for y in range(y0, y1):
                    if abs(x - cx) < 0.6 and abs(y - cy) < 0.6:
                        p.put(x, y, (255, 214, 80) if color != ROSE else (120, 10, 24), 0.02)
                    elif (x + y) % 2:
                        p.put(x, y, tuple(min(255, int(c * 1.15)) for c in color), 0.04)
    return paint


def build():
    """(2026-12-22) The muchachas of the finale's bar (gen_finale_mourner.lady, Act IV), box for box and with their paint, on this
    rig and on the dead's sugar skull: the tiered folklorico skirt with its ribbons, the crown of marigolds, lashes, rosy cheeks.
    One rose in the crown: the one they kiss and throw (El Beso de la Muerte)."""
    m = Model('salsa_dancer', 7140, tex=256)
    rig_hands(m)
    # two tiers off the hips, the hem's hung under them (skirt > skirt_2: the animations swing and flare them)
    m.add(bone('skirt', [0, 8, 0], 'torso', [m.box([-8.5, 6, -8.5], [17, 2, 17], lady.PINK, extra=lady.tier(lady.RIBBONS[0]), noise=0.05),
                                             m.box([-9.5, 4, -9.5], [19, 2, 19], lady.PINK, extra=lady.tier(lady.RIBBONS[1]), noise=0.05)]))
    m.add(bone('skirt_2', [0, 4, 0], 'skirt', [m.box([-11, 2, -11], [22, 2, 22], lady.PINK, extra=lady.tier(lady.RIBBONS[2]), noise=0.05)]))
    flowers = lady.crown(m, rose=True)
    flowers.append(m.box([6, 22.5, -9.4], [4, 4, 4], ROSE, extra=flower_paint(ROSE)))
    m.add(bone('flowers', [0, 24, 0], 'body', flowers))
    m.add(bone('lashes', [0, 19, -8], 'body', lady.makeup(m)))
    m.add(bone('hair', [0, 22, 4], 'body'))                       # nothing on it now; the animations still key it
    out = m.save()
    looks(m)
    return out


def looks(m):
    """The four dresses, on the dead's bone (gen_muertos.turned)."""
    import gen_muertos
    import gen_muertos_papon as gmp
    base = np.asarray(gen_muertos.turned('salsa_dancer').convert('RGBA')).copy()
    g = json.load(open(os.path.join(ASSETS, 'geo/entity/salsa_dancer.geo.json')))['minecraft:geometry'][0]
    by = {b['name']: b for b in g['bones']}
    for i, (dress, ribbons) in enumerate(LOOKS):
        img = base.copy()
        for x0, y0, w, h in gmp.rect_list(by['skirt'].get('cubes', []) + by['skirt_2'].get('cubes', [])):
            for y in range(y0, min(img.shape[0], y0 + h)):
                for x in range(x0, min(img.shape[1], x0 + w)):
                    if img[y, x, 3] and i:                             # painted in Act IV's colours: each to this dress's, its shading kept
                        px = img[y, x, :3].astype(float)
                        painted = (lady.PINK, lady.PINK_DK) + lady.RIBBONS
                        k = min(range(5), key=lambda q: np.abs(px - painted[q]).sum())
                        to = np.array(dress if k < 2 else ribbons[k - 2], float)
                        img[y, x, :3] = np.clip(to * px.sum() / sum(painted[0] if k < 2 else painted[k]), 0, 255)
        Image.fromarray(img, 'RGBA').save(os.path.join(ASSETS, 'textures/entity/salsa_dancer_%d.png' % i))


# ===================================================================== animations

BEAT = 0.47


class S(Pinned):
    pins = []


def t(n):
    return round(n * BEAT, 4)


ARM_UP_R = [-10, 0, 168]          # straight up over her head (her hand in his for the twirl)
HIP_L = [10, -30, -38]            # left hand on her hip
FLOURISH_R = [-30, 0, 112]        # right arm up and out, the wrist turned


def hips(a, n, amount=7):
    """The hips (torso roll) swinging on every beat for n beats, the skirt following a little late."""
    a.rot('torso', [(t(i), [0, amount * 0.5 * (1 if i % 2 else -1), amount * (1 if i % 2 else -1)]) for i in range(n + 1)])
    a.rot('skirt', [(round(t(i) + 0.08, 4), [0, -amount * (1 if i % 2 else -1), -amount * 1.2 * (1 if i % 2 else -1)]) for i in range(n)]
          + [(t(n), [0, amount, amount * 1.2])])


def salsa_a():
    """The basic: forward on 1-2-3, hold, back on 5-6-7, hold; the hips on every beat; her right arm up flourishing."""
    a = S('salsa_a', t(8), True)
    hips(a, 8)
    a.pos('root', [(t(0), [0, 0, 0]), (t(1), [0, 0.5, -1.6]), (t(2), [0, 0, -0.8]), (t(3), [0, 0, 0]), (t(4), [0, 0, 0]),
                   (t(5), [0, 0.5, 1.6]), (t(6), [0, 0, 0.8]), (t(7), [0, 0, 0]), (t(8), [0, 0, 0])])
    a.rot('arm_r', [(t(i), [FLOURISH_R[0] + (8 if i % 2 else -8), FLOURISH_R[1] + (14 if i % 4 < 2 else -14), FLOURISH_R[2]]) for i in range(9)])
    a.rot('arm_l', [(0, HIP_L), (t(8), HIP_L)])
    a.rot('body', [(t(i), [0, (6 if i % 4 < 2 else -6), (3 if i % 2 else -3)]) for i in range(9)])
    a.rot('hair', [(t(i) + 0.1, [6 if i % 2 else -2, 0, 4 if i % 2 else -4]) for i in range(8)] + [(t(8), [0, 0, 0])])
    a.rot('leg_r', [(t(i), [-14 if i in (1, 5) else 0, 0, 0]) for i in range(9)])
    a.rot('leg_l', [(t(i), [-14 if i in (2, 6) else 0, 0, 0]) for i in range(9)])
    return a


def salsa_b():
    """Side to side, then on 5-6-7 a full turn, both arms up, the skirt flying out."""
    a = S('salsa_b', t(8), True)
    hips(a, 4)
    a.pos('root', [(t(0), [0, 0, 0]), (t(1), [-1.4, 0.4, 0]), (t(2), [0, 0, 0]), (t(3), [1.4, 0.4, 0]), (t(4), [0, 0, 0]), (t(8), [0, 0, 0])])
    a.rot('root', [(t(0), [0, 0, 0]), (t(4.5), [0, 0, 0]), (t(7), [0, 360, 0], 'easeInOutSine'), (t(8), [0, 360, 0])], 'lin')
    a.rot('arm_r', [(0, [-20, 0, 70]), (t(4), [-20, 0, 70]), (t(4.6), ARM_UP_R), (t(7.2), ARM_UP_R), (t(8), [-20, 0, 70])])
    a.rot('arm_l', [(0, [-20, 0, -70]), (t(4), [-20, 0, -70]), (t(4.6), [-10, 0, -150]), (t(7.2), [-10, 0, -150]), (t(8), [-20, 0, -70])])
    a.scale('skirt', [(0, [1, 1, 1]), (t(4.6), [1, 1, 1]), (t(5.6), [1.25, 0.9, 1.25]), (t(7), [1.25, 0.9, 1.25]), (t(8), [1, 1, 1])])
    a.scale('skirt_2', [(0, [1, 1, 1]), (t(4.6), [1, 1, 1]), (t(5.6), [1.35, 0.85, 1.35]), (t(7), [1.35, 0.85, 1.35]), (t(8), [1, 1, 1])])
    a.rot('body', [(t(i), [0, 0, (4 if i % 2 else -4)]) for i in range(9)])
    return a


def salsa_c():
    """A cross-body lead and a shimmy: the shoulders shaking, the arms out like wings, a kick on 4 and 8."""
    a = S('salsa_c', t(8), True)
    a.rot('torso', [(round(i * BEAT / 4, 4), [0, 9 if i % 2 else -9, 0]) for i in range(33)], 'lin')
    a.rot('arm_r', [(t(i), [-30, 10, 100 + (12 if i % 2 else -6)]) for i in range(9)])
    a.rot('arm_l', [(t(i), [-30, -10, -100 - (12 if i % 2 else -6)]) for i in range(9)])
    a.rot('root', [(t(0), [0, 0, 0]), (t(2), [0, -40, 0]), (t(4), [0, 0, 0]), (t(6), [0, 40, 0]), (t(8), [0, 0, 0])])
    a.pos('root', [(t(i), [0, 0.6 if i % 2 else 0, 0]) for i in range(9)])
    a.rot('leg_r', [(t(3.5), [0, 0, 0]), (t(4), [-40, 0, 0]), (t(4.5), [0, 0, 0])])
    a.rot('leg_l', [(t(7.5), [0, 0, 0]), (t(8), [-40, 0, 0])])
    a.rot('skirt', [(t(i), [0, (12 if i % 2 else -12), 0]) for i in range(9)])
    a.rot('body', [(t(i), [-6 if i % 4 == 0 else 0, 0, 0]) for i in range(9)])
    return a


def rise():
    """2.0 s: up out of the floor, spinning, arms rising; a pose on the last beat: right arm high, left on her hip."""
    a = S('rise', 2.0, 'hold')
    a.pos('root', [(0, [0, -26, 0]), (1.2, [0, 0.6, 0], 'easeOutBack'), (1.5, [0, 0, 0]), (2.0, [0, 0, 0])])
    a.rot('root', [(0, [0, -540, 0]), (1.3, [0, 0, 0], 'easeOutCubic'), (2.0, [0, 0, 0])], 'lin')
    a.rot('arm_r', [(0, [-10, 0, 160]), (1.3, [-10, 0, 160]), (1.6, FLOURISH_R, 'easeOutBack'), (2.0, FLOURISH_R)])
    a.rot('arm_l', [(0, [-10, 0, -160]), (1.3, [-10, 0, -160]), (1.6, HIP_L, 'easeOutBack'), (2.0, HIP_L)])
    a.scale('skirt', [(0, [1.3, 0.8, 1.3]), (1.3, [1.3, 0.8, 1.3]), (1.7, [1, 1, 1]), (2.0, [1, 1, 1])])
    a.scale('skirt_2', [(0, [1.4, 0.8, 1.4]), (1.3, [1.4, 0.8, 1.4]), (1.7, [1, 1, 1]), (2.0, [1, 1, 1])])
    a.rot('body', [(1.5, [0, 0, 0]), (1.7, [-10, 0, 8], 'easeOutBack'), (2.0, [-8, 0, 8])])
    a.sound(0.1, 'whoosh')
    return a


def twirled():
    """5.5 s (110 t): her right hand up into his (0-0.4); three turns under it (0.4-2.4), the skirt flying; facing him again;
    the dip (2.9-4.0: back over his arm, her left arm flung out); up (4.0-4.6); a few steps together, hips going."""
    a = S('twirled', 5.5, 'hold')
    a.rot('arm_r', [(0, FLOURISH_R), (0.4, ARM_UP_R, 'easeOutBack'), (2.4, ARM_UP_R), (2.8, [-60, 0, 40]), (4.0, [-60, 0, 40]),
                    (4.6, FLOURISH_R), (5.5, FLOURISH_R)])
    a.rot('arm_l', [(0, HIP_L), (0.4, [-10, 0, -80]), (2.4, [-10, 0, -80]), (2.9, [-40, 0, -130], 'easeOutBack'), (4.0, [-40, 0, -140]),
                    (4.6, HIP_L), (5.5, HIP_L)])
    a.rot('root', [(0, [0, 0, 0]), (0.4, [0, 0, 0]), (2.4, [0, 1080, 0], 'easeInOutSine'), (5.5, [0, 1080, 0])], 'lin')
    a.scale('skirt', [(0, [1, 1, 1]), (0.6, [1.3, 0.85, 1.3]), (2.2, [1.3, 0.85, 1.3]), (2.7, [1, 1, 1]), (5.5, [1, 1, 1])])
    a.scale('skirt_2', [(0, [1, 1, 1]), (0.6, [1.45, 0.8, 1.45]), (2.2, [1.45, 0.8, 1.45]), (2.7, [1, 1, 1]), (5.5, [1, 1, 1])])
    a.rot('torso', [(0, [0, 0, 0]), (2.6, [0, 0, 0]), (2.9, [-42, 0, 0], 'easeOutQuad'), (3.8, [-46, 0, 0]), (4.3, [0, 0, 0], 'easeInOutSine'),
                    (4.6, [0, 0, 0])] + [(round(4.6 + i * BEAT, 3), [0, 4, 7 if i % 2 else -7]) for i in range(1, 3)])
    a.pos('root', [(0, [0, 0, 0]), (2.6, [0, 0, 0]), (2.9, [0, -2.5, 0]), (3.8, [0, -3, 0]), (4.3, [0, 0, 0]), (5.5, [0, 0, 0])])
    a.rot('leg_r', [(2.6, [0, 0, 0]), (2.9, [-50, 0, 0]), (3.8, [-50, 0, 0]), (4.3, [0, 0, 0])])
    a.rot('hair', [(0.4, [0, 0, 0]), (0.8, [30, 0, 20]), (2.2, [30, 0, 20]), (2.6, [0, 0, 0]), (2.9, [40, 0, 0]), (3.8, [44, 0, 0]),
                   (4.3, [0, 0, 0])])
    a.sound(0.6, 'whoosh').sound(1.3, 'whoosh').sound(2.0, 'whoosh')
    return a


def mourn():
    a = S('mourn', 4.0, True)
    a.rot('torso', [(0, [22, 0, 0]), (2.0, [26, 0, 2]), (4.0, [22, 0, 0])])
    a.rot('arm_r', [(0, [8, 0, 4]), (4.0, [8, 0, 4])])
    a.rot('arm_l', [(0, [-60, 30, -10]), (2.0, [-64, 30, -10]), (4.0, [-60, 30, -10])])
    return a


def vanish():
    """0.8 s: a spin down into the floor, arms up over her head, the skirt flying out (rise, backwards)."""
    a = S('vanish', 0.8, 'hold')
    a.pos('root', [(0, [0, 0, 0]), (0.15, [0, 0.6, 0]), (0.8, [0, -26, 0], 'easeInCubic')], 'lin')
    a.rot('root', [(0, [0, 0, 0]), (0.8, [0, 540, 0], 'easeInCubic')], 'lin')
    a.rot('arm_r', [(0, FLOURISH_R), (0.2, [-10, 0, 160], 'easeOutBack'), (0.8, [-10, 0, 160])])
    a.rot('arm_l', [(0, HIP_L), (0.2, [-10, 0, -160], 'easeOutBack'), (0.8, [-10, 0, -160])])
    a.scale('skirt', [(0, [1, 1, 1]), (0.3, [1.3, 0.8, 1.3]), (0.8, [1.3, 0.8, 1.3])])
    a.scale('skirt_2', [(0, [1, 1, 1]), (0.3, [1.4, 0.8, 1.4]), (0.8, [1.4, 0.8, 1.4])])
    a.sound(0.05, 'whoosh')
    return a


def kiss():
    """1.3 s (SalsaDancerEntity.State.KISS, 26 t): her right hand up to the rose in her hair (0-0.25), down to her lips, a kiss
    on it, her head tipped (0.3-0.5), drawn back over her shoulder (0.55) and thrown overarm at you (0.65: KISS_THROW), her
    whole body after it, the skirt swinging; a flourish, and back into the dance."""
    a = S('kiss', 1.3, 'hold')
    hair = [-160, -20, 40]
    lips = [-120, 40, 30]
    back = [-170, 10, 60]
    throw = [-70, 0, 20]
    a.rot('arm_r', [(0, FLOURISH_R), (0.25, hair, 'easeOutQuad'), (0.38, lips, 'easeInOutSine'), (0.5, lips), (0.58, back, 'easeOutQuad'),
                    (0.68, throw, 'easeInExpo'), (0.9, [-80, 0, 40]), (1.3, FLOURISH_R, 'easeInOutSine')])
    a.rot('arm_l', [(0, HIP_L), (0.5, HIP_L), (0.6, [-40, 0, -70], 'easeOutQuad'), (0.9, [-30, 0, -90]), (1.3, HIP_L, 'easeInOutSine')])
    a.rot('torso', [(0, [0, 0, 0]), (0.38, [8, 10, 0], 'easeInOutSine'), (0.5, [6, 12, 0]), (0.58, [-14, -20, 0], 'easeOutQuad'),
                    (0.7, [22, 18, 0], 'easeInExpo'), (0.95, [8, 6, 0]), (1.3, [0, 0, 0], 'easeInOutSine')])
    a.rot('body', [(0, [0, 0, 0]), (0.4, [0, 0, 8]), (0.58, [-6, 0, -4]), (0.7, [10, 0, 4], 'easeInExpo'), (1.3, [0, 0, 0], 'easeInOutSine')])
    a.rot('skirt', [(0, [0, 0, 0]), (0.7, [0, 20, 14], 'easeOutQuad'), (1.0, [0, -10, -8]), (1.3, [0, 0, 0])])
    a.rot('leg_r', [(0.55, [0, 0, 0]), (0.7, [-30, 0, 0], 'easeOutQuad'), (1.0, [0, 0, 0])])
    a.rot('hair', [(0.6, [0, 0, 0]), (0.75, [24, 0, 10]), (1.1, [0, 0, 0])])
    a.sound(0.66, 'whoosh')
    return a


def p4(name):
    with open(os.path.join(ASSETS, 'voice/boss2.json'), encoding='utf-8') as f:
        return json.load(f)['beats']['p4.' + name] / 20


def duet():
    """P4_MUCHACHAS, from p4.her to the end of it: his partner (boss/GuardianScene has where the two of them are; tools/duo.py their hands; his half: gen_boss_anims.b_p4_muchachas). Up out of the
    floor beside him, round and round, and her hand is in his; six beats of it side by side, out to the house; round before him, under his one arm and then his other; in under it, a hand on his
    chest; out along it and back; over it, a foot in the air; and he lets go."""
    import duo
    IO, OUT, IN = 'easeInOutSine', 'easeOutQuad', 'easeInQuad'
    t0, step_, twirl, holds, never, dip, falls, end = (p4(k) for k in ('her', 'step', 'twirl', 'holds', 'never', 'dip', 'falls', 'muchachas_end'))
    at = lambda t: round(t - t0, 3)
    a = S('duet', at(end), 'hold')
    rot, st = {'r': [], 'l': []}, {'r': [], 'l': []}

    def key(side, t, pose, ease=IO):
        r = duo.near(pose[0], rot[side][-1][1]) if rot[side] else pose[0]
        rot[side].append((at(t), r, ease))
        st[side].append((at(t), pose[1], ease))

    def hold(side, t, place, ease=IO, lean=(0, 0, 0)):
        """Her hand on a place, from where he stands."""
        key(side, t, duo.reach(side, duo.place(t, p4, False, *place), 3, most=2.5, lean=lean)[:2], ease)
    up_r, up_l = ([-10, 0, 160], 1.0), ([-10, 0, -160], 1.0)
    HIP, HIGH = ([-20, 0, -46], .95), ([-16, 0, -140], 1.15)
    key('r', t0, up_r), key('l', t0, up_l)
    key('r', t0 + .7, up_r), key('l', t0 + .8, up_l)
    for t, place, e in duo.joined(p4):
        hold('r', t, place, e)
    key('l', t0 + 1.25, HIGH, 'easeOutBack')
    n = int((twirl - step_) / duo.BEAT)
    for i in range(n - 1):
        key('l', step_ + (i + .5) * duo.BEAT, HIGH if i % 2 else HIP, OUT)
    over = ([-6, 0, 170], 1.95)
    key('r', twirl + .15, over), key('l', twirl + .15, ([-10, 0, -84], 1.0))
    key('r', holds - .4, over), key('l', holds - .4, ([-10, 0, -84], 1.0))
    # in under it: her hand on his chest, the other on her hip
    chest, HIP_R = (-.62, 1.25, 1.22), ([-20, 0, 46], .95)
    hold('l', holds + .05, chest), key('r', holds + .1, HIP_R)
    hold('l', never + 2.42, chest), key('r', never + 2.42, HIP_R)
    # out to the end of his arm, and back
    out = lambda t: (duo.hers(t, p4)[0] * .58, 1.6, .35)
    key('l', never + 2.6, ([-10, 0, -100], 1.0))
    hold('l', never + 2.95, out(never + 2.95), OUT), hold('l', never + 3.15, out(never + 3.15)), key('r', never + 2.92, ([-16, 0, 128], 1.2), OUT), key('r', never + 3.15, ([-16, 0, 128], 1.2))
    key('l', never + 3.38, ([-10, 0, -100], 1.0)), key('r', never + 3.38, ([-20, 0, 60], 1.0))
    key('l', dip + .15, ([-30, 0, -36], 1.1), OUT), key('r', dip + .2, ([-14, 0, 150], 1.25), OUT)
    key('l', falls - .05, ([-30, 0, -36], 1.1)), key('r', falls - .05, ([-14, 0, 158], 1.25))
    key('l', falls + .3, ([-10, 0, -168], 1.2), IN), key('r', falls + .3, ([-10, 0, 165], 1.2), IN)
    for s_ in ('r', 'l'):
        a.rot('arm_' + s_, rot[s_], 'lin')
        a.pos('arm_' + s_, [(0, [0, 0, 0]), (.8, [0, 0, 0]), (1.4, [0, 0, -3], IO), (at(twirl) - .1, [0, 0, -3]), (at(twirl) + .12, [0, 0, 0], IO), (at(holds) - .4, [0, 0, 0]), (at(holds), [0, 0, -3], IO), (at(end), [0, 0, -3])], 'lin')
        a.scale('arm_%s_mesh' % s_, [(t, [max(.6, min(1, 1 - (k - 1) * .26)), k, max(.6, min(1, 1 - (k - 1) * .26))], e) for t, k, e in st[s_]], 'lin')
        a.pos('hand_' + s_, [(t, [0, -(k - 1) * 6.5, 0], e) for t, k, e in st[s_]], 'lin')
    # up, turning; round before him, three times; out along his arm, once, and back; and over, her head away from him
    TILT = -46
    a.rot('root', [(0, [0, -720, 0]), (.95, [0, 0, 0], 'easeOutCubic'), (at(twirl) + .1, [0, 0, 0]), (at(holds) - .1, [0, -1080, 0], IO), (at(never) + 2.5, [0, -1080, 0]), (at(never) + 2.97, [0, -720, 0], OUT), (at(never) + 3.15, [0, -720, 0]), (at(dip) - .15, [0, -1080, -6], IO),
                   (at(dip) + .15, [0, -1080, TILT], OUT), (at(falls), [0, -1080, TILT - 5], IO), (at(falls) + .3, [0, -1080, TILT + 12], IN), (at(end), [0, -1080, 0])], 'lin')
    a.pos('root', [(0, [0, -27, 0]), (.75, [0, .8, 0], 'easeOutBack'), (.95, [0, 0, 0], IO)]
          + [k for i in range(n) for k in ((at(step_ + i * duo.BEAT), [0, -.3, 0], IO), (at(step_ + (i + .5) * duo.BEAT), [0, 1.1, 0], OUT))]
          + [(at(twirl), [0, 0, 0], IO), (at(twirl) + .2, [0, .8, 0], IO), (at(holds) - .3, [0, .8, 0]), (at(holds), [0, 0, 0], IO), (at(never) + 2.58, [0, 0, 0]), (at(never) + 2.8, [0, .9, 0], IO), (at(never) + 2.97, [0, 0, 0], IO), (at(dip) - .2, [0, 0, 0]),
             (at(dip) + .15, [0, 1.5, 0], OUT), (at(falls), [0, 1.2, 0], IO), (at(falls) + .55, [0, -44, 0], 'easeInCubic'), (at(end), [0, -44, 0])], 'lin')
    sway = [(at(step_ + (i + .5) * duo.BEAT), [-3, 9 if i % 2 else -9, 13 if i % 2 else -13], IO) for i in range(n - 1)]
    close = [(at(holds + .1 + i * duo.BEAT), [-2, 0, -4 if i % 2 else 5], IO) for i in range(1, int((never + 2.4 - holds) / duo.BEAT))]
    a.rot('torso', [(0, [0, 0, 0]), (1.0, [0, 0, 0]), (1.3, [-7, 0, 5], 'easeOutBack')] + sway + [(at(twirl), [0, 0, 0], IO), (at(holds) - .4, [0, 0, 0]), (at(holds), [-3, 0, 4], IO)] + close
          + [(at(never) + 2.55, [0, 0, 0], IO), (at(never) + 2.97, [-8, 0, -8], OUT), (at(never) + 3.15, [-8, 0, -8]), (at(dip) - .2, [0, 0, 0], IO), (at(dip) + .2, [-8, 0, -14], OUT), (at(falls), [-10, 0, -18], IO), (at(falls) + .5, [0, 0, 0], IN)], 'lin')
    a.rot('skirt', [(0, [0, 0, 0]), (1.2, [0, 0, 0])] + [(t + .08, [0, -v[1], -v[2] * 1.2], e) for t, v, e in sway + close] + [(at(dip) - .3, [0, 0, 0], IO), (at(dip) + .3, [0, 0, 20], IO), (at(falls), [0, 0, 20])], 'lin')
    for b_, f in (('skirt', 1.3), ('skirt_2', 1.45)):
        a.scale(b_, [(0, [f, .8, f]), (.8, [f, .8, f]), (1.2, [1, 1, 1], IO), (at(twirl) + .1, [1, 1, 1]), (at(twirl) + .45, [f + .1, .8, f + .1], OUT), (at(holds) - .4, [f, .85, f]), (at(holds), [1, 1, 1], IO), (at(never) + 2.55, [1, 1, 1]), (at(never) + 2.85, [f, .85, f], OUT),
                     (at(never) + 3.15, [1.1, 1, 1.1], IO), (at(dip) - .2, [f, .85, f], IO), (at(dip) + .3, [1, 1, 1], IO), (at(falls), [1, 1, 1]), (at(falls) + .4, [f, 1.2, f], OUT)], 'lin')
    # (hers with his: out to the one side, out to the other)
    legs = {1: [(0, [0, 0, 0])], -1: [(0, [0, 0, 0])]}
    for i in range(n):
        t, g = at(step_ + (i + .5) * duo.BEAT), 1 if i % 4 < 2 else -1
        legs[g] += [(t, [-10, 0, 17 * g], OUT), (round(t + duo.BEAT * .5, 3), [0, 0, 2 * g], IO)]
        legs[-g] += [(t, [8, 0, 0], IO), (round(t + duo.BEAT * .5, 3), [0, 0, 0], IO)]
    for g, kick, back in ((1, [-14, 0, -6], [-14, 0, -6]), (-1, [-74, 0, 8], [-80, 0, 8])):
        legs[g] += [(at(dip) - .3, [0, 0, 0], IO), (at(dip) + .2, kick, OUT), (at(falls), back, IO), (at(falls) + .4, [0, 0, 0], IO)]
    a.rot('leg_r', legs[1], 'lin')
    a.rot('leg_l', legs[-1], 'lin')
    a.rot('hair', [(0, [30, 0, 20]), (.7, [30, 0, 20]), (1.1, [0, 0, 0], IO), (at(twirl) + .1, [0, 0, 0]), (at(twirl) + .5, [32, 0, 20], OUT), (at(holds) - .5, [30, 0, 20]), (at(holds), [0, 0, 0], IO), (at(dip) - .2, [0, 0, 0]), (at(dip) + .3, [10, 0, -44], OUT), (at(falls), [10, 0, -46])], 'lin')
    return a


ANIMS = [duet, salsa_a, salsa_b, salsa_c, rise, twirled, mourn, vanish, kiss]


def write_anims():
    data = {'format_version': '1.8.0', 'animations': {}}
    for fn in ANIMS:
        a = fn()
        data['animations']['animation.salsa_dancer.' + a.name] = guard_brows(a.compile())
    with open(OUT_ANIM, 'w', newline='\n') as f:
        json.dump(data, f, separators=(',', ':'))
    return OUT_ANIM


if __name__ == '__main__':
    print(build())
    print(write_anims())
