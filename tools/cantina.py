"""The two empty glasses he has out of nowhere (the tequila scene, BossState.CHUG; 2026-12-24): the finale's tumbler (finale_props/house glass()) with nothing
in it, one in each fist of papon_boss; the pieces they end in; the bottle's last drop. One texel a unit, packed by gen_weapons.patch, moved by b_chug."""
import os
import sys

from relics import blank, px

GLASS = {'w': (240, 250, 250, 235), 'g': (176, 208, 214, 255), 'b': (128, 164, 174, 255), '.': (0, 0, 0, 0), 's': (255, 255, 255, 255)}
SIDE = ['wwww', 'gs.g', 'g..g', 'g..g', 'bbbb']      # cut out, not see-through: his model is drawn with no blending


def cup(face, w, h):
    art = ['wwww', 'w..w', 'w..w', 'wwww'] if face == 'up' else ['bbbb'] * 4 if face == 'down' else SIDE
    a = blank(w, h)
    for y, r in enumerate(art):
        for x, k in enumerate(r):
            px(a, x, y, GLASS[k][:3], GLASS[k][3])
    return a


def piece(face, w, h):
    a = blank(w, h)
    for y in range(h):
        for x in range(w - y):
            px(a, x, y, GLASS['w' if x == 0 or y == 0 else 'g'][:3], 235)
    return a


def last(face, w, h):
    from gear import TEQ
    a = blank(w, h, TEQ[2])
    px(a, 0, 0, TEQ[3])
    return a


# the aura farm (2026-12-24): the rose he conducts with and throws to her (fight_props/src/model.py; gen_band gives the stands the same one), and the finale's
# star on his wink
sys.path.insert(0, os.path.join(os.path.dirname(os.path.abspath(__file__)), 'fight_props'))
import rig as props  # noqa: E402

STAR = ['...w...', '...w...', '..ywy..', 'wwwwwww', '..ywy..', '...w...', '...w...']


def star(face, w, h):
    a = blank(w, h)
    for y, r in enumerate(STAR):
        for x, k in enumerate(r):
            if k != '.':
                px(a, x, y, (255, 255, 246) if k == 'w' else (255, 226, 130))
    return a


PIECES = ['piece_%d' % i for i in range(1, 7)]
BONES = ['cup_r', 'cup_l', 'drop', 'flung', 'rose', 'rose_bite', 'star'] + PIECES


def rig(m, bone, hand_r, hand_l):
    """Empty bones on the model (gen_weapons.patch puts the boxes on them): the glasses in his fists, the rest off no bone of his."""
    m.add(bone('cup_r', hand_r, 'arm_r'))
    m.add(bone('cup_l', hand_l, 'arm_l'))
    m.add(bone('rose', hand_r, 'arm_r'))
    m.add(bone('rose_bite', BITE, 'body'))                                     # the same rose, in his teeth
    m.add(bone('star', [7, 20.5, -9.6], 'body'))
    for n in ['drop'] + PIECES:
        m.add(bone(n, [0, 1, 0]))
    m.add(bone('flung', FLUNG))                                               # the bottle once it has left his hand: off no arm, so nothing swings it but the throw


BITE = [0, 9.9, -9.4]           # between his teeth
FLUNG = [-10, -3, 0]            # the middle of gear.bottle


def held(cube, s):
    """{bone: cubes}"""
    from gear import bottle
    out = {'cup_r': [cube(s, [-12, 0.5, -2], [4, 5, 4], cup)], 'cup_l': [cube(s, [8, 0.5, -2], [4, 5, 4], cup)], 'drop': [cube(s, [-0.5, 0, -0.5], [1, 2, 1], last)]}
    for i, n in enumerate(PIECES):
        k = 2 + i % 2
        out[n] = [cube(s, [-k / 2, 1 - k / 2, 0], [k, k, 0], piece, only=('north', 'south'))]
    out['flung'] = bottle(cube, s)
    # held like a baton: the stem through his fist, the bloom out at the far end
    out['rose'] = props.cubes(s, props.model.rose(), (180, 0, 0), (-10, 5, 0))
    # the stem across his teeth, the bloom out past his left cheek
    bitten = props.model.rose()
    for p in bitten:                                                          # (its leaves turned clear of his face)
        p['tr'] = list(p['tr']) + [((0, 0, 0), (0, 20, 0))]
    out['rose_bite'] = props.cubes(s, bitten, (0, 0, -90), (-4.8, BITE[1], BITE[2]))
    s.tag = 'glow'
    out['star'] = [cube(s, [3.5, 17, -9.6], [7, 7, 0], star, only=('north',))]
    s.tag = ''
    return out
