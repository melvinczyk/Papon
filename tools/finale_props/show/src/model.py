"""The show's props (3dixel; docs/FINALE.md §9; placed by finale/Show): the four's instruments, the drum kit, the amps, the lamps, the
breaker, the cue card, the banner. One pixel per unit. The guitars' origin is where the strumming hand meets the strings, the neck along +x
(the player's left), the front toward +z; the kit's is the floor under its kick drum, its front toward +z; a stick's is the hand's end.
"""
import importlib.util
import os

import numpy as np

_s = importlib.util.spec_from_file_location('act4_model', os.path.join(os.path.dirname(os.path.abspath(__file__)), '../../act4/src/model.py'))
A = importlib.util.module_from_spec(_s)
_s.loader.exec_module(A)
box, solid, part, rgb, pal, write, FONT = A.box, A.solid, A.part, A.rgb, A.pal, A.write, A.FONT
STEEL, RED, PURPLE, CLOTH, YELLOW, OAK, BLUE = A.STEEL, A.RED, A.PURPLE, A.CLOTH, A.YELLOW, A.OAK, A.BLUE
FONT.update({'0': ['###', '#.#', '#.#', '#.#', '###'], '1': ['.#.', '##.', '.#.', '.#.', '###'], '7': ['###', '..#', '.#.', '.#.', '.#.'],
             'M': ['#.#', '###', '###', '#.#', '#.#'], 'X': ['#.#', '#.#', '.#.', '#.#', '#.#'], 'K': ['#.#', '#.#', '##.', '#.#', '#.#'], 'Z': ['###', '..#', '.#.', '#..', '###']})
MAPLE = pal('#6a4420', '#94642e', '#bc8a48', '#dcae6a', '#f2d29a')
ROSE = pal('#1c0f0a', '#2e1a12', '#42281a', '#5a3a26', '#78523a')
BLACK = pal('#060608', '#0e0e12', '#1a1a20', '#2a2a34', '#44444e')
BRASS = pal('#6a4a10', '#9a7018', '#c89a28', '#ecc44c', '#fff0a0')
CRIMSON = pal('#4a0408', '#7c0a10', '#b0141c', '#d82a30', '#ff6058')
BURST = pal('#1c0a04', '#46180a', '#8a3c10', '#d07a1c', '#ffc040')


def breaker():
    """The venue's breaker: a grey box as tall as a man's chest, striped, POWER on it, a slot for its lever."""
    f, t = (-9, 0, -4), (9, 28, 0)
    tex = solid(f, t, STEEL, 2)
    img = rgb(np.full((56, 36), 2), STEEL)
    for i in range(56):
        for j in range(36):
            if i < 6 or i >= 50:
                img[i, j] = np.array(YELLOW[2] if (i + j) // 4 % 2 else BLACK[1])
    write(img, 'POWER', 8, 10, CRIMSON[3])
    img[18:48, 15:21] = np.array(BLACK[0])
    tex['front'] = img
    return [part(f, t, tex)]


def lever():
    """Its lever, from the hinge (the origin) up +y, a red grip on its end."""
    return [box((-0.8, 0, -0.8), (0.8, 11, 0.8), STEEL, 4), box((-3, 10, -1.2), (3, 13, 1.2), CRIMSON, 3)]


PROPS = {'breaker': breaker, 'lever': lever}


def build_parts():
    out = []
    for i, fn in enumerate((breaker, lever)):
        for p in fn():
            q = dict(p)
            dx = (i - 3) * 44
            q['from'], q['to'] = (p['from'][0] + dx, *p['from'][1:]), (p['to'][0] + dx, *p['to'][1:])
            q['tr'] = [((pv[0] + dx, pv[1], pv[2]), r) for pv, r in p['tr']]
            out.append(q)
    return out
