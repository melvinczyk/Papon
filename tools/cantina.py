"""The two empty glasses he has out of nowhere (the tequila scene, BossState.CHUG; 2026-12-24): the finale's tumbler (finale_props/house glass()) with nothing
in it, one in each fist of papon_boss; the pieces they end in; the bottle's last drop. One texel a unit, packed by gen_weapons.patch, moved by b_chug."""
from relics import blank, px

GLASS = {'w': (240, 250, 250, 235), 'g': (176, 208, 214, 255), 'b': (128, 164, 174, 255), '.': (0, 0, 0, 0), 's': (255, 255, 255, 255)}
SIDE = ['wgw', 's.g', 'g.g', 'bbb']      # cut out, not see-through: his model is drawn with no blending


def cup(face, w, h):
    art = ['www', 'w.w', 'www'] if face == 'up' else ['bbb'] * 3 if face == 'down' else SIDE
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


PIECES = ['piece_%d' % i for i in range(1, 7)]
BONES = ['cup_r', 'cup_l', 'drop', 'flung'] + PIECES


def rig(m, bone, hand_r, hand_l):
    """Empty bones on the model (gen_weapons.patch puts the boxes on them): the glasses in his fists, the rest off no bone of his."""
    m.add(bone('cup_r', hand_r, 'arm_r'))
    m.add(bone('cup_l', hand_l, 'arm_l'))
    for n in ['drop'] + PIECES:
        m.add(bone(n, [0, 1, 0]))
    m.add(bone('flung', FLUNG))                                               # the bottle once it has left his hand: off no arm, so nothing swings it but the throw


FLUNG = [-10, -3, 0]            # the middle of gear.bottle


def held(cube, s):
    """{bone: cubes}"""
    from gear import bottle
    out = {'cup_r': [cube(s, [-11.5, 1.5, -1.5], [3, 4, 3], cup)], 'cup_l': [cube(s, [8.5, 1.5, -1.5], [3, 4, 3], cup)], 'drop': [cube(s, [-0.5, 0, -0.5], [1, 2, 1], last)]}
    for i, n in enumerate(PIECES):
        k = 2 + i % 2
        out[n] = [cube(s, [-k / 2, 1 - k / 2, 0], [k, k, 0], piece, only=('north', 'south'))]
    out['flung'] = bottle(cube, s)
    return out
