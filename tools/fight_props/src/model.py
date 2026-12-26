"""The props of the fight's cutscenes, made with 3dixel (boxes and cards, one texel a unit) in colours of codixel's hue-shifted ramps (ramps.json). +z is the
front, +y up. Light from the upper left; every tone patch is something: a petal's edge, a vein, the shine down a pane, a crease.
    python tools/fight_props/look.py           the pictures"""
import json
import math
import os
import sys

import numpy as np

sys.path.insert(0, os.path.join(os.path.expanduser('~'), '.claude/skills/3dixel/core'))
from kit import part  # noqa: E402

PAL = {k: np.array(v) / 255 for k, v in json.load(open(os.path.join(os.path.dirname(os.path.abspath(__file__)), 'ramps.json'))).items()}


def art(rows, key):
    """Letters to texels: key[letter] = (ramp, tone[, alpha])."""
    a = np.zeros((len(rows), len(rows[0]), 4))
    for y, r in enumerate(rows):
        assert len(r) == len(rows[0]), (y, r)
        for x, k in enumerate(r):
            if k not in '.-=':
                c = key[k]
                a[y, x, :3], a[y, x, 3] = PAL[c[0]][c[1]], c[2] if len(c) > 2 else 1
    return a


def tones(rows, ramp, d=0):
    """Digits are tones of one ramp, d added."""
    n = len(PAL[ramp]) - 1
    return art(rows, {str(i): (ramp, max(0, min(n, i + d))) for i in range(10)})


def turn(p, *tr):
    p['tr'] = p['tr'] + list(tr)
    return p


def card(w, h, y, z, front, back=None, tr=()):
    """A plane w wide and h high standing on y, z out from the middle; drawn from both sides."""
    p = part((-w / 2, y, z), (w / 2, y + h, z), {'front': front, 'back': front[:, ::-1] if back is None else back}, tr=tr)
    p['double'] = True
    return p


def block(f, t, faces, key, liquid=False):
    """A box from letters: 'side' is the four round it unless a face has its own."""
    tex = {}
    for face in ('front', 'back', 'left', 'right', 'top', 'bottom'):
        r = faces.get(face, faces.get('side') if face not in ('top', 'bottom') else None)
        if r is not None:
            tex[face] = art(r, key)
    p = part(f, t, tex)
    if liquid:
        p['liquid'] = True
    return p


# ================================================================== the bottle

# (glass is as clear as a glass block: its frame, its shine, nothing between)
G = {'w': ('glass', 5), 'l': ('glass', 4), 'm': ('glass', 3), 'd': ('glass', 2), 'k': ('glass', 1),
     'Y': ('gold', 5), 'y': ('gold', 4), 'g': ('gold', 3), 'o': ('gold', 2), 'c': ('paper', 4), 'p': ('paper', 3), 's': ('paper', 2), 'R': ('rose', 4), 'r': ('rose', 3), 'q': ('rose', 2),
     'T': ('leaf', 4), 't': ('leaf', 3), 'u': ('leaf', 2), 'v': ('leaf', 1), 'a': ('amber', 3), 'A': ('amber', 4), 'b': ('amber', 2), 'n': ('ink', 0), 'i': ('ink', 1)}

# square, as everything in this world is: the frame and the slanting shine of a glass block, the label on its front, a thick foot
FRONT = ['wwlllmm',
         'YYYYYyg',
         'TccTccT',
         'uTcTcTu',
         'cuTtTus',
         'ccaAacp',
         'RRRRRrq',
         'l--w--m',
         'mmmdddk']
BACK = ['mlllwww',
        'm-----w',
        'm-gyy-w',
        'm-psc-w',
        'm-scc-l',
        'm-psc-l',
        'm--w--l',
        'm-w---l',
        'kdddmmm']
LEFT = ['wwwwlll',
        'w---w-l',
        'w--w--l',
        'w-w--wl',
        'l---w-l',
        'l--w--l',
        'l-----m',
        'l-----m',
        'mmmmmmd']
RIGHT = ['llllmmm',
         'l---w-m',
         'l--w--m',
         'l-w--wm',
         'm---w-m',
         'm--w--m',
         'm-----m',
         'm-----m',
         'mmmdddd']


def spirit(h):
    """The tequila, 6 by {@code h}: a bright skin on top, amber down to rust at its foot, a bubble or two."""
    def side(d):
        rows = [''.join('5' if y == 0 else str(4 - (y > h * 0.45) - (y >= h - 1)) for _ in range(6)) for y in range(h)]
        for x, y in ((1, 3), (4, 5), (2, 6)):
            if y < h - 1:
                rows[y] = rows[y][:x] + str(int(rows[y][x]) + 1) + rows[y][x + 1:]
        return tones(rows, 'amber', d)
    top = tones(['555554', '555444', '554444', '544444', '544444', '444443'], 'amber')
    return {'front': side(0), 'left': side(0), 'right': side(0), 'back': side(0), 'top': top, 'bottom': tones(['222222'] * 6, 'amber')}


def bottle(full=1.0, stopper=True):
    """17 high, four boxes and the drink: a square añejo bottle, an agave on its label over a red band, gold foil round the foot of its neck, a big cork."""
    out = [block((-3.5, 0, -3.5), (3.5, 9, 3.5), {'front': FRONT, 'back': BACK, 'left': LEFT, 'right': RIGHT, 'bottom': ['ddddddd', 'dkkkkkd', 'dkmmmkd', 'dkmmmkd', 'dkmmmkd', 'dkkkkkd', 'ddddddd'],
                                                          'top': ['wwwwwll', 'w-----l', 'w-----l', 'w-----l', 'l-----m', 'l-----m', 'lllmmmm']}, G)]
    if full > 0:
        h = max(1, round(7 * full))
        p = part((-3, 1, -3), (3, 1 + h, 3), spirit(h))
        p['liquid'] = True
        out.append(p)
    out.append(block((-2.5, 9, -2.5), (2.5, 10, 2.5), {'front': ['wwllm'], 'left': ['wwwll'], 'right': ['lmmmm'], 'back': ['mmmll'], 'top': ['wwwll', 'w---l', 'w---m', 'l---m', 'llmmm']}, G))
    out.append(block((-1.5, 10, -1.5), (1.5, 14, 1.5), {'front': ['wlm', 'w-m', 'w-m', 'Yyg'], 'left': ['wwl', 'w-l', 'w-l', 'YYy'], 'right': ['llm', 'l-m', 'l-m', 'ygg'], 'back': ['mml', 'm-l', 'm-l', 'ggy']}, G))
    if stopper:
        k = {str(i): ('cork', i) for i in range(6)}
        p = block((-2, 14, -2), (2, 17, 2), {'front': ['5443', '4342', '3221'], 'left': ['5544', '4354', '3322'], 'right': ['3332', '3212', '2111'], 'back': ['3233', '2132', '1112'], 'top': ['5554', '5344', '5434', '4443'], 'bottom': ['2222', '2112', '2112', '2221']}, k)
        p['stopper'] = True
        out.append(p)
    return out


# ================================================================== the glasses

JFRONT = ['YYYYYYYYg',
          'nnnnnnnnn',
          'nnccccpnn',
          'nccccccpn',
          'ncnncnnpn',
          'ncnncnnpn',
          'nccnnccpn',
          'nnccccpnn',
          'nnpnpnpnn',
          'nRnnnnnRn',
          'gggggggoo',
          'l---w---m',
          'mmmmmdddk']


def jug():
    """The handle, a litre and three quarters: the same square glass, a black label with a gold rim and a skull on it, a glass grip at its side."""
    def wall(hi, lo, foot):
        return [hi * 9] + [hi + ''.join('w' if (x + y) in (7, 14) and 0 < x < 6 else '-' for x in range(7)) + lo for y in range(11)] + [foot * 9]
    out = [block((-4.5, 0, -4.5), (4.5, 13, 4.5), {'front': JFRONT, 'back': wall('l', 'l', 'm'), 'left': wall('w', 'l', 'l'), 'right': wall('l', 'm', 'd'), 'top': ['wwwwwwlll'] + ['w-------l'] * 7 + ['lllllmmmm'], 'bottom': ['ddddddddd'] + ['dkkkkkkkd'] * 7 + ['ddddddddd']}, G)]
    p = part((-4, 1, -4), (4, 11, 4), {})
    f = [''.join('5' if y == 0 else str(4 - (y > 4) - (y >= 9)) for _ in range(8)) for y in range(10)]
    for x, y in ((1, 3), (6, 6), (3, 7), (5, 2)):
        f[y] = f[y][:x] + str(int(f[y][x]) + 1) + f[y][x + 1:]
    p['tex'] = {k: tones(f, 'amber') for k in ('front', 'back', 'left', 'right')} | {'top': tones(['55555554', '55555444', '55544444', '55444444', '54444444', '54444444', '54444443', '44444433'], 'amber')}
    p['liquid'] = True
    out.append(p)
    out.append(block((-2.5, 13, -2.5), (2.5, 14, 2.5), {'front': ['wwllm'], 'left': ['wwwll'], 'right': ['lmmmm'], 'back': ['mmmll'], 'top': ['wwwll', 'w---l', 'w---m', 'l---m', 'llmmm']}, G))
    out.append(block((-1.5, 14, -1.5), (1.5, 17, 1.5), {'front': ['wlm', 'w-m', 'Yyg'], 'left': ['wwl', 'w-l', 'YYy'], 'right': ['llm', 'l-m', 'ygg'], 'back': ['mml', 'm-l', 'ggy']}, G))
    k = {str(i): ('cork', i) for i in range(6)}
    out.append(block((-2, 17, -2), (2, 20, 2), {'front': ['5443', '4342', '3221'], 'left': ['5544', '4354', '3322'], 'right': ['3332', '3212', '2111'], 'back': ['3233', '2132', '1112'], 'top': ['5554', '5344', '5434', '4443'], 'bottom': ['2222', '2112', '2112', '2221']}, k))
    # the grip
    v = {'front': ['w'] + ['l'] * 6 + ['m'], 'left': ['w'] * 5 + ['l'] * 3, 'right': ['l'] * 5 + ['m'] * 3, 'back': ['l'] * 6 + ['m'] * 2, 'top': ['w'], 'bottom': ['d']}
    out.append(block((6.5, 3, -0.5), (7.5, 11, 0.5), v, G))
    for y in (3, 10):
        out.append(block((4.5, y, -0.5), (6.5, y + 1, 0.5), {'front': ['lm'], 'back': ['ml'], 'top': ['wl'], 'bottom': ['dd']}, G))
    return out


def tumbler():
    """6 high, empty: a square tumbler with walls you can see the thickness of, a glass block's shine, a heavy foot."""
    rim = ['wwwwl', 'w...l', 'w...l', 'w...m', 'lllmm']
    out = [block((-2.5, 0, -2.5), (2.5, 6, 2.5), {'front': ['wwwwl', 'l--wm', 'l-w-m', 'lw--m', 'lmmmd', 'mdddk'], 'left': ['wwwww', 'w---l', 'w--wl', 'w-w-l', 'lllmm', 'mmmdd'],
                                                  'right': ['wllll', 'l--wm', 'l-w-m', 'm---m', 'mmmmd', 'mdddd'], 'back': ['llwww', 'm--wl', 'm-w-l', 'mw--l', 'dmmml', 'dddmm'], 'top': rim, 'bottom': ['ddddd', 'dkkkd', 'dkmkd', 'dkkkd', 'ddddd']}, G)]
    out.append(part((-1.5, 2, -1.5), (1.5, 2, 1.5), {'top': art(['wll', 'lmm', 'lmd'], G)}))                 # the floor of it
    for i, r in enumerate((['m..', '...', 'mmm'], ['m..', '...', 'mmm'], ['..l', '...', 'lll'], ['..l', '...', 'lll'])):
        out.append(card(3, 3, 3, 1.5, art(r, G), tr=[((0, 0, 0), (0, 90 * i, 0))]))                            # its inside
    return out


# ================================================================== the rose

# one petal, root at the bottom: lit along its left shoulder, creased down the middle a tone under, dark where the next one lies on it
INNER = ['.45.', '4543', '4433', '3432', '3322']
OUTER = ['34543', '45444', '34343', '24332', '.232.']
LIP = ['.565.', '55554']                       # the top of it, curled over: the light catches it
LEAF = ['..4..', '.443.', '44332', '34232', '33322', '.322.', '..2..']


def petal(w, h, r, y, tilt, yaw, a, dark=1, d=0):
    """Standing on y, r out, leaning out by {@code tilt}; its inside a tone down."""
    n = tones(a, 'rose', d)
    return card(w, h, y, r, n, tones([q[::-1] for q in a], 'rose', d - dark), tr=[((0, y, r), (tilt, 0, 0)), ((0, 0, 0), (0, yaw, 0))])


def rose(stem=12):
    """The bloom 8 across on a long stem: a wound bud, four petals round it, four opened ones with their lips curled over, sepals, two leaves, thorns."""
    out = []
    y0 = stem
    # the bud: a spiral from above, one petal wound over the next from the side
    bud = [['455', '344', '433', '332'], ['544', '433', '343', '232'], ['443', '433', '332', '221'], ['454', '443', '343', '322']]
    out.append(part((-1.5, y0 + 1, -1.5), (1.5, y0 + 5, 1.5), dict(zip(('front', 'right', 'back', 'left'), (tones(b, 'rose') for b in bud)), top=tones(['545', '512', '443'], 'rose')), tr=[((0, 0, 0), (0, 45, 0))]))
    for i in range(4):
        out.append(petal(4, 5, 1.75, y0 + 0.4, (13, 17, 11, 15)[i], 90 * i + (4, -3, 5, -4)[i], INNER, d=(0, -1, -1, 0)[i]))
    for i in range(4):
        yaw, tilt, d = 45 + 90 * i + (-5, 4, 3, -4)[i], (42, 47, 38, 44)[i], (0, -1, 0, 0)[i]
        out.append(petal(5, 5, 1.2, y0, tilt, yaw, OUTER, d=d))
        # the lip goes on from the petal's top edge, over and down
        t = math.radians(tilt)
        ry, rz = y0 + 5 * math.cos(t), 1.2 + 5 * math.sin(t)
        lip = tones(LIP, 'rose', d)
        out.append(card(5, 2, ry, rz, lip, tones([q[::-1] for q in LIP], 'rose', d - 2), tr=[((0, ry, rz), (tilt + 62, 0, 0)), ((0, 0, 0), (0, yaw, 0))]))
    for i in range(4):
        out.append(card(2, 4, y0 - 0.2, 0.6, tones(['.4', '43', '43', '32'][:4], 'leaf'), tr=[((0, y0 - 0.2, 0.6), (74 + 8 * (i % 2), 0, 0)), ((0, 0, 0), (0, 90 * i + 12, 0))]))
    # the hip it sits on, and the stem: light down its left
    out.append(part((-1, y0 - 1, -1), (1, y0 + 1, 1), {k: tones(v, 'leaf') for k, v in {'front': ['44', '32'], 'left': ['44', '43'], 'right': ['32', '21'], 'back': ['32', '22'], 'bottom': ['11', '11']}.items()}))
    f = ''.join('3' if y % 5 != 3 else '4' for y in range(stem - 1))
    out.append(part((-0.5, 0, -0.5), (0.5, stem - 1, 0.5), {'front': tones(list(f), 'leaf'), 'left': tones(list(f), 'leaf', 1), 'right': tones(list(f), 'leaf', -1), 'back': tones(list(f), 'leaf', -1), 'bottom': tones(['4'], 'leaf')}))
    # leaves off the stem, each with its trunk and two side veins; thorns
    vein = ['..3..', '.334.', '43344', '34343', '43334', '.434.', '..3..']
    for y, yaw, tilt in ((stem * 0.55, 68, 52), (stem * 0.3, -104, 58)):
        up = tones(vein, 'leaf')
        out.append(card(5, 7, y, 0.4, tones([q[::-1] for q in vein], 'leaf', -1), up, tr=[((0, y, 0.4), (tilt, 0, 0)), ((0, 0, 0), (0, yaw, 0))]))
    for y, yaw in ((stem * 0.78, -40), (stem * 0.42, 150), (stem * 0.16, 30)):
        p = part((0.5, round(y), 0), (1.5, round(y) + 1, 0), {'front': tones(['4'], 'cork'), 'back': tones(['3'], 'cork')}, tr=[((0, 0, 0), (0, yaw, 0))])
        p['double'] = True
        out.append(p)
    return out


# ================================================================== the voucher

def coupon():
    """7 by 11, one thick: a taco under a red rim, the stub with its gold star below the perforation, its end torn off a roll."""
    K = dict(G, S=('amber', 4), e=('amber', 3), E=('amber', 2), L=('lime', 3), G=('lime', 1), O=('rose', 4))
    face = ['R.RrR.R', 'RRRRRrr', 'RcccccR', 'RcLOLcr', 'RSSSSer', 'RSeeeEr', 'Rppppsr', 'cRcrcRc', 'RcYYYcr', 'RcYyocr', 'RRRrrrq']
    back = ['r.rrr.r', 'rrrrrrr', 'rpppppr', 'rpsspsr', 'rpppppr', 'rpspssr', 'rpppppr', 'prprprp', 'rpspspr', 'rpppppr', 'rrrrqqq']
    side = [[c] for c in 'RRcRRpRcRRr']
    return [turn(block((-3.5, 0, -0.5), (3.5, 11, 0.5), {'front': face, 'back': back, 'left': [k[0] for k in side], 'right': [k[0] for k in side], 'top': ['R.RrR.R'], 'bottom': ['rrrrrrq']}, K))]


# ================================================================== a Jarrito

def jarrito(flavour='red'):
    """14 high: soda to the shoulders in a square bottle, a white label with the little clay jug on it, a crimped gold cap."""
    f = 'soda_' + flavour
    K = dict(G, **{str(i): (f, i) for i in range(6)})
    body = {'front': ['54443', '53332', 'cctcp', 'c444p', 'c433p', 'cc3cs', '23232', '32221'], 'left': ['55444', '54333', 'ccccc', 'c4c4c', 'cc4cc', 'cccpp', '32323', '33222'],
            'right': ['44333', '43332', 'cccpp', 'c3c3p', 'cc3cp', 'cppps', '23232', '22221'], 'back': ['34444', '33334', 'pcccc', 'pnnnc', 'pcccc', 'pnncc', '23232', '12223'], 'top': ['55444', '54444', '44443', '44433', '44333'], 'bottom': ['22222', '21112', '21112', '21112', '22222']}
    return [block((-2.5, 0, -2.5), (2.5, 8, 2.5), body, K),
            block((-1.5, 8, -1.5), (1.5, 13, 1.5), {'front': ['wlm', 'w-m', '544', '543', '433'], 'left': ['wwl', 'w-l', '554', '544', '443'], 'right': ['llm', 'l-m', '433', '433', '332'], 'back': ['mml', 'm-l', '344', '334', '333']}, K),
            block((-2, 13, -2), (2, 14, 2), {'front': ['YgYg'], 'left': ['YyYy'], 'right': ['gogo'], 'back': ['ogog'], 'top': ['YYYy', 'YRRg', 'YRrg', 'yggo'], 'bottom': ['oooo', 'o..o', 'o..o', 'oooo']}, K)]


# ================================================================== la chancla

def chancla():
    """9 by 14: a two-tone rubber sole worn pale where the foot goes, a strap from between the toes to each side."""
    K = {str(i): ('blue', i) for i in range(6)} | {'c': ('paper', 4), 'p': ('paper', 3), 's': ('paper', 2)}
    top = ['..33333..', '.3444433.', '344554433', '345555433', '344554433', '334444332', '333444332', '333444332', '334454332', '344555432', '345555432', '334554332', '.3344332.', '..33332..']
    tread = ['..11111..', '.1212121.', '121212121', '111111111', '121212121', '111111111', '121212121', '111111111', '121212121', '111111111', '121212121', '111111111', '.1212121.', '..11111..']
    im = {'top': art(top, K), 'bottom': art(tread, K)}
    out = [part((-4.5, 0, -7), (4.5, 2, 7), im)]
    # its edge, cut like the picture: a pale stripe through the blue
    for z, x0, x1 in ((7, -2.5, 2.5), (6, -3.5, 3.5), (5, -4.5, 4.5)):
        n = int(x1 - x0)
        for s_, face in ((1, 'front'), (-1, 'back')):
            q = part((x0, 0, z * s_), (x1, 2, z * s_), {face: art(['c' * n, '2' * n] if s_ > 0 else ['p' * n, '1' * n], K)})
            out.append(q)
    for x, z0, z1 in ((4.5, -5, 5), (3.5, -6, 6), (2.5, -7, 7)):
        n = z1 - z0
        out.append(part((-x, 0, z0), (-x, 2, z1), {'left': art(['c' * n, '2' * n], K)}))
        out.append(part((x, 0, z0), (x, 2, z1), {'right': art(['p' * n, '1' * n], K)}))
    S = {'front': ['c'], 'back': ['p'], 'left': ['c'], 'right': ['s'], 'top': ['c'], 'bottom': ['s']}
    out.append(block((-0.5, 2, -4), (0.5, 4, -3), {k: v * (1 if k in ('top', 'bottom') else 2) for k, v in S.items()}, K))
    for d in (1, -1):
        long = {'top': ['cp', 'cc', 'cp', 'cc', 'cp', 'cc', 'ps'], 'bottom': ['ss'] * 7, 'front': ['pp'], 'back': ['pp'], 'left': ['cpcpcpc'], 'right': ['spspsps']}
        out.append(shift(turn(block((-1, 3, -0.5), (1, 4, 6.5), long, K), ((0, 0, 0), (0, 45 * d, 0))), (0, 0, -3.5)))      # from the post back to the side
        x = 4.5 * d
        out.append(block((min(x, x - d), 2, 0), (max(x, x - d), 4, 2), {'front': ['p', 'p'], 'back': ['p', 'p'], 'left': ['cc', 'cp'], 'right': ['ps', 'ps'], 'top': ['c', 'p']}, K))
    return out


def shift(p, d):
    """Moved after its turns."""
    q = dict(p)
    q['from'], q['to'] = tuple(np.add(p['from'], d)), tuple(np.add(p['to'], d))
    q['tr'] = [(tuple(np.add(c, d)), r) for c, r in p['tr']]
    return q


PROPS = {'bottle': bottle, 'empty': lambda: bottle(0, False), 'handle': jug, 'glass': tumbler, 'coupon': coupon, 'jarrito_red': jarrito, 'jarrito_yellow': lambda: jarrito('yellow'), 'chancla': chancla, 'rose': rose}


def build_parts(name='bottle'):
    return PROPS[name]()
