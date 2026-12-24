"""Scene 5's coupon (boss/TaleScene, client/TaleFx) and scene 6's crust (client/GuardianFx): one texel is a sixteenth of a block at scale 1. Built by
tools/gen_tale_props.py. (The figures of his memories that were here went with them, 2026-12-24: he only says it.)"""
import os
import sys

import numpy as np

sys.path.insert(0, os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', '..', 'finale_props'))
import pix  # noqa: E402
from pix import Pix, cut  # noqa: E402


def ramp(name, cols):
    if name not in pix.RAMPS:
        pix.RAMPS[name] = cols
        pix.PAL[name] = np.array([pix.hexc(h) for h in cols])
        pix.KEYS.append(name)


def coupon():
    """The one you came with (item/taco_coupon.png, blown up to his hand): a taco on it, a stub, a corner he has thumbed."""
    from PIL import Image
    im = np.asarray(Image.open(os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', '..', '..', 'src/main/resources/assets/papon/textures/item/taco_coupon.png')).convert('RGBA'), float) / 255
    ys, xs = np.nonzero(im[..., 3] > 0.5)
    im = im[ys.min():ys.max() + 1, xs.min():xs.max() + 1]
    im[..., 3] = (im[..., 3] > 0.5) * 1.0
    h, w = im.shape[:2]
    return [pix.part((-w / 2, -h / 2, 0.25), (w / 2, h / 2, 0.25), {'front': im}), pix.part((-w / 2, -h / 2, -0.25), (w / 2, h / 2, -0.25), {'back': im[:, ::-1] * [0.82, 0.82, 0.82, 1]})]


ramp('crust', ['#2c1408', '#55290f', '#7e4418', '#a96224', '#d18d3a', '#f0bd62'])
ramp('flesh', ['#8a5a22', '#c48f3c', '#eac66e', '#fbe8ac', '#fff8dc'])


def crust(seed):
    """Scene 6: a plate of what he was baked in, four texels by four (the front of him is covered in them): scorched skin outside, lit from the top left, blistered here
    and there; what is under it steaming and pale; broken where it broke."""
    r = np.random.default_rng(seed)
    out, back = Pix(4, 4, 'crust', 3), Pix(4, 4, 'flesh', 3)
    for y in range(4):
        for x in range(4):
            out.t[y, x] += (1 if y == 0 else 0) + (0.6 if x == 0 else 0) - (1 if y == 3 else 0) - (0.6 if x == 3 else 0)
            back.t[y, x] -= 1 if x in (0, 3) or y in (0, 3) else 0
    for x, y in r.integers(0, 4, (2, 2)):
        out.t[y, x] -= 2                         # a blister, and the light on its lip
        if y > 0:
            out.t[y - 1, x] += 1
    for x, y in [((0, 0), (3, 3)), ((3, 0),), ((0, 3), (1, 3)), ((3, 3), (0, 0))][seed % 4]:
        out.on[y, x] = False
        back.on[y, 3 - x] = False
    return cut(out, -2, 2, -0.5, 0.5, back=back)


PROPS = {'tale_coupon': coupon, 'tale_crust_a': lambda: crust(0), 'tale_crust_b': lambda: crust(1), 'tale_crust_c': lambda: crust(2), 'tale_crust_d': lambda: crust(3)}
