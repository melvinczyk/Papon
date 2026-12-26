"""Scene 5's coupon (boss/TaleScene, client/TaleFx): one texel is a sixteenth of a block at scale 1. Built by tools/gen_tale_props.py. (The figures of his memories that were here went with them, 2026-12-24: he only says it.)"""
import os
import sys

import numpy as np

sys.path.insert(0, os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', '..', 'finale_props'))
import pix  # noqa: E402


def coupon():
    """The one you came with (item/taco_coupon.png, blown up to his hand): a taco on it, a stub, a corner he has thumbed."""
    from PIL import Image
    im = np.asarray(Image.open(os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', '..', '..', 'src/main/resources/assets/papon/textures/item/taco_coupon.png')).convert('RGBA'), float) / 255
    ys, xs = np.nonzero(im[..., 3] > 0.5)
    im = im[ys.min():ys.max() + 1, xs.min():xs.max() + 1]
    im[..., 3] = (im[..., 3] > 0.5) * 1.0
    h, w = im.shape[:2]
    return [pix.part((-w / 2, -h / 2, 0.25), (w / 2, h / 2, 0.25), {'front': im}), pix.part((-w / 2, -h / 2, -0.25), (w / 2, h / 2, -0.25), {'back': im[:, ::-1] * [0.82, 0.82, 0.82, 1]})]


PROPS = {'tale_coupon': coupon}
