"""The party's props (3dixel; docs/FINALE_ACT4.md; placed by finale/Room and Show): the height chart by the door, the BETTER tag, the support group's
candle, the Nehemoth's tally, Red's end stone, the better sword, a very long straw, Zero's chests (one shut, one open, one open and full of chests), the
-1000 AURA sign, a chair, a fork, a salad, a roast chicken, a banana, a coat, the power pole and its dropped wire, a book for an autograph, the pillow on
its chair, a tower speaker of nothing. One pixel per unit, each on y 0 with its front toward +z; what is held has its origin where the hand is.
"""
import importlib.util
import os

import numpy as np

_s = importlib.util.spec_from_file_location('act4_model_p', os.path.join(os.path.dirname(os.path.abspath(__file__)), '../../act4/src/model.py'))
A = importlib.util.module_from_spec(_s)
_s.loader.exec_module(A)
box, solid, part, rgb, pal, write, FONT = A.box, A.solid, A.part, A.rgb, A.pal, A.write, A.FONT
STEEL, RED, PURPLE, CLOTH, YELLOW, OAK, BLUE, PAPER, MEAT, TEAL = A.STEEL, A.RED, A.PURPLE, A.CLOTH, A.YELLOW, A.OAK, A.BLUE, A.PAPER, A.MEAT, A.TEAL
FONT.update({'0': ['###', '#.#', '#.#', '#.#', '###'], '1': ['.#.', '##.', '.#.', '.#.', '###'], '-': ['...', '...', '###', '...', '...'],
             'M': ['#.#', '###', '###', '#.#', '#.#'], 'K': ['#.#', '#.#', '##.', '#.#', '#.#'], '!': ['.#.', '.#.', '.#.', '...', '.#.']})
END = pal('#a8a878', '#c4c48c', '#dcdca0', '#eeeeb8', '#fafad0')
CHEST = pal('#3a240c', '#5c3a14', '#8a5a20', '#a8702c', '#c48c40')
GREEN = pal('#123a14', '#1e6424', '#349238', '#5cc050', '#9ce47c')
GOLD = pal('#6a4a10', '#9a7018', '#d8a428', '#fcd44c', '#fff4b0')
ROAST = pal('#5a2408', '#8a3c10', '#b85c1c', '#dc8430', '#f4b060')
BLACK = pal('#060608', '#0e0e12', '#1a1a20', '#2a2a34', '#44444e')
LEATHER = pal('#0a1420', '#122438', '#1c3854', '#2c5072', '#446c90')


def signed(w, h, d, ramp, base, lines, color, glow=False, border=None):
    """A flat board w x h with lettering on its front: lines of (text, x, y)."""
    img = rgb(np.full((h, w), base), ramp)
    if border is not None:
        img[0, :] = img[-1, :] = img[:, 0] = img[:, -1] = np.array(border)
    for text, x, y in lines:
        write(img, text, x, y, color)
    if glow:
        a = np.where(np.abs(img[..., :3] - np.array(color)).sum(-1, keepdims=True) < 0.02, 2.0, 1.0)
        img = np.concatenate([img[..., :3], np.full(img.shape[:2] + (1,), 2.0)], -1)
    f, t = (-w / 2, 0, -d), (w / 2, h, 0)
    tex = solid(f, t, ramp, base)
    tex['front'] = img
    return part(f, t, tex)


def heightchart():
    """YOU MUST BE THIS STRONG, a board with a ruler up it and an arrow far over a kobold's head."""
    w, h = 40, 60
    img = rgb(np.full((h, w), 2), YELLOW)
    img[0, :] = img[-1, :] = img[:, 0] = img[:, -1] = np.array(RED[2])
    for i, line in enumerate(('YOU MUST', 'BE THIS', 'STRONG')):
        write(img, line, (w - len(line) * 4) // 2 + 1, 12 + i * 7, RED[1])
    for r in range(4, h - 2, 4):
        img[r, 1:(6 if r % 8 else 9)] = np.array(OAK[0])
    img[4:6, 9:38] = np.array(RED[3])
    img[2:8, 34:36] = np.array(RED[3])
    img[36:56, 14:26] = np.array(YELLOW[1])       # somebody's silhouette, not tall enough
    img[34:40, 16:24] = np.array(YELLOW[1])
    f, t = (-w / 2, 2, -1), (w / 2, 2 + h, 0)
    tex = solid(f, t, YELLOW, 2)
    tex['front'] = img
    return [part(f, t, tex), box((-w / 2 - 2, 0, -2), (-w / 2, h + 5, 1), OAK, 2), box((w / 2, 0, -2), (w / 2 + 2, h + 5, 1), OAK, 2), box((-w / 2 - 3, 0, -5), (-w / 2 + 1, 2, 4), OAK, 1), box((w / 2 - 1, 0, -5), (w / 2 + 3, 2, 4), OAK, 1)]


def better():
    return [signed(30, 11, 1, PAPER, 3, [('BETTER', 4, 3)], RED[2], border=BLUE[1])]


def tally():
    """The Nehemoth's back: tally marks, fives of them, scratched in."""
    w, h = 26, 30
    img = np.zeros((h, w, 4))
    for r in range(4):
        for c in range(4):
            x, y = 1 + c * 6, 1 + r * 7
            for i in range(4):
                img[y:y + 5, x + i] = (*np.array(CLOTH[3 if (r + c + i) % 3 else 2]), 1)
            for i in range(5):
                img[y + 4 - i, x - 1 + i if x - 1 + i >= 0 else 0] = (*np.array(CLOTH[4]), 1)
    f, t = (-w / 4, -h / 4, -0.1), (w / 4, h / 4, 0)
    tex = {k: None for k in ('left', 'right', 'top', 'bottom', 'back')}
    tex['front'] = img
    return [part(f, t, tex)]


def endstone():
    rng = np.random.default_rng(8)
    f, t = (-4, 0, -4), (4, 8, 4)
    tex = solid(f, t, END, 2)
    for k in tex:
        tex[k] = tex[k].copy()
        n = tex[k].shape
        m = rng.random(n[:2])
        tex[k][m < 0.22] = np.array(END[1])
        tex[k][m > 0.86] = np.array(END[4])
    return [part(f, t, tex)]


def bettersword():
    """The better sword: gold and violet, far too big, its blade along +x like the guitar it stands in for."""
    glow = pal('#5a20c0', '#7a30f0', '#a060ff', '#c090ff', '#f0e0ff')
    out = [box((-9, -0.8, -0.2), (-1, 0.8, 1.2), OAK, 2, streak=2), box((-11, -1.6, -0.6), (-9, 1.6, 1.6), GOLD, 3), box((-1, -5, -0.4), (1.4, 5, 1.4), GOLD, 3)]
    out += [part((1.4, -2, 0), (24, 2, 1), solid((1.4, -2, 0), (24, 2, 1), CLOTH, 3)), part((1.4, -0.6, -0.15), (22, 0.6, 1.15), solid((1.4, -0.6, -0.15), (22, 0.6, 1.15), glow, 3, glow=True)),
            part((24, -1.2, 0.1), (26.5, 1.2, 0.9), solid((24, -1.2, 0.1), (26.5, 1.2, 0.9), CLOTH, 4)), box((-0.4, -1.3, 1.4), (1, 1.3, 2), RED, 3)]
    return out


def aura():
    """-1000 AURA, lit red."""
    w, h = 44, 13
    img = rgb(np.full((h, w), 1), BLACK)
    write(img, '-1000 AURA', 2, 4, np.array([1.0, 0.25, 0.22]))
    lit = np.abs(img - np.array([1.0, 0.25, 0.22])).sum(-1) < 0.02
    img[0, :] = img[-1, :] = img[:, 0] = img[:, -1] = np.array([1.0, 0.25, 0.22])
    img = np.concatenate([img, np.full(img.shape[:2] + (1,), 2.0)], -1)
    f, t = (-w / 2, 0, -1), (w / 2, h, 0)
    tex = solid(f, t, BLACK, 2)
    tex['front'] = img
    return [part(f, t, tex)]


def fork():
    return [box((-0.5, 0, -0.5), (0.5, 12, 0.5), STEEL, 4), box((-2, 12, -0.5), (2, 13, 0.5), STEEL, 4)] + [box((x, 13, -0.4), (x + 0.8, 17, 0.4), STEEL, 4) for x in (-2, -0.4, 1.2)]


def banana():
    return [box((-0.9, -3, -0.9), (0.9, 1, 0.9), YELLOW, 3), box((-0.7, 1, -0.4), (0.7, 3.6, 1.0), CLOTH, 3), box((-1.6, -0.4, -1.2), (-0.9, 1, 1.2), YELLOW, 2), box((0.9, -0.4, -1.2), (1.6, 1, 1.2), YELLOW, 2)]


def coat():
    """Somebody very big's coat, over an arm."""
    return [box((-7, -16, -2), (7, 0, 2), LEATHER, 2, streak=5), box((-8, -3, -2.6), (8, 1, 2.6), LEATHER, 3), box((-0.5, -15, 2), (0.5, -2, 2.3), GOLD, 2)]


def notebook():
    return [box((-4, 0, -0.6), (4, 10, 0.6), RED, 2), box((-3.6, 0.4, 0.6), (3.6, 9.6, 0.9), PAPER, 4)]


def endlamp():
    """The little stand a Wisp stands on to be a lamp."""
    return [box((-3, 0, -3), (3, 1, 3), GOLD, 2), box((-0.6, 1, -0.6), (0.6, 5, 0.6), GOLD, 3), box((-1.6, 5, -1.6), (1.6, 5.8, 1.6), GOLD, 3)]


PROPS = {'heightchart': heightchart, 'better': better, 'tally': tally, 'endstone': endstone, 'bettersword': bettersword, 
         'aura': aura, 'fork': fork, 'banana': banana, 'coat': coat, 'notebook': notebook, 'endlamp': endlamp}


def build_parts():
    out = []
    for i, fn in enumerate(PROPS.values()):
        for p in fn():
            q = dict(p)
            dx = (i % 7 - 3) * 60
            q['from'], q['to'] = (p['from'][0] + dx, *p['from'][1:]), (p['to'][0] + dx, *p['to'][1:])
            q['tr'] = [((pv[0] + dx, pv[1], pv[2]), r) for pv, r in p['tr']]
            out.append(q)
    return out
