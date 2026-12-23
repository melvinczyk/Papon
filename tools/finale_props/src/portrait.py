"""The photo on his ofrenda: Papon himself, rendered from the boss's own rig and texture (papon_boss: his own eyes, lids, brows and
mouth, posed as OfrendaFace poses them), in three-quarter view, chin up, glancing off to the side with a smirk and a wink, like a
headshot somebody caught him in. (2026-12-17, the user, on one with a face drawn on it: "its not even his eyes or mouth and its
creepy... I just dont want him staring": never draw him a face, never have him look straight out of the picture.)

  python3.11 tools/finale_props/src/portrait.py      then tools/gen_finale_props.py

  portrait.png         the picture, 176 x 128 (16 pixels a unit of the frame)
  portrait_left.png    it comes alive in Act I (OfrendaBlocking.photo): both eyes open, off to one side...
  portrait_right.png   ...and to the other
  portrait_empty.png   he has left it
"""
import math
import os
import sys

import numpy as np
from PIL import Image

HERE = os.path.dirname(os.path.abspath(__file__))
os.chdir(os.path.join(HERE, '..', '..', '..'))
sys.path.insert(0, 'tools')
import finale_animatic as A  # noqa: E402

W, H, BORDER, AA = 176, 128, 7, 4
KEEP = {'root', 'torso', 'body', 'arm_r', 'arm_r_mesh', 'hand_r', 'arm_l', 'arm_l_mesh', 'hand_l', 'hair', 'wisps', 'brow_r', 'brow_l', 'mouth',
        'lip_up', 'mouth_in', 'lip_low', 'mouth_corner_r', 'mouth_corner_l', 'eye_r', 'eye_l', 'lid_r', 'lid_l', 'leg_r', 'leg_l'}
LIGHT = np.array([-0.35, 0.55, 0.75])


def pos(x, y):
    return [0, 0, 0, x, y, 0, 1, 1, 1]


def lid(a):                                   # OfrendaFace.lid
    s = 0.2 + 0.47 * a if a > 0 else 0
    return [0] * 6 + [1 if s else 0, s, 1 if s else 0]


def corner(up, side):                         # OfrendaFace.corner
    return [0, 0, -side * up * 22, -side * max(0, up) * 0.4, up, 0, 1, 1, 1]


def face(lids, brows, eyes, grin=(1.0, 0.6)):
    return {'lid_r': lid(lids[0]), 'lid_l': lid(lids[1]), 'brow_r': pos(0, brows[0]), 'brow_l': pos(0, brows[1]), 'eye_r': pos(-eyes, 0.15),
            'eye_l': pos(-eyes, 0.15), 'mouth': [0] * 6 + [1.08, 1, 1], 'mouth_in': [0] * 6 + [1, 0.001, 1],
            'mouth_corner_r': corner(grin[0], -1), 'mouth_corner_l': corner(grin[1], 1)}


at = A.R.Atlas()
rig = A.Rig('papon_boss', 'papon_boss', 'papon_finale', at)
at.bake()


def photo(look):
    # a studio sweep: deep wine, lighter behind him, in flat steps
    y, x = np.mgrid[0:H * AA, 0:W * AA] / AA
    d = np.hypot((x - W * 0.46) / W, (y - H * 0.42) / H)
    step = np.clip(np.floor((1.05 - d * 1.5) * 8) / 8, 0.1, 1)[..., None]
    back = np.array([0.10, 0.045, 0.085]) + step * np.array([0.30, 0.13, 0.19])
    cv = A.Canvas(W * AA, H * AA, [0, 1.12, 4.3], [0.02, 0.93, 0], 22, 0, at)
    cv.color[:] = back
    if look:
        M, vis = rig.pose('', 0, [b for b in rig.names if b not in KEEP], {**{b: [0] * 6 + [1] * 3 for b in KEEP}, **look})
        P, UV, _ = rig.world(A.T(0, 0.2, 0) @ A.Rz(-6) @ A.Rx(-5) @ A.T(0, -0.2, 0) @ A.Ry(180 + 30), M, vis)
        n = np.cross(P[:, 1] - P[:, 0], P[:, 3] - P[:, 0])
        n /= np.linalg.norm(n, axis=1)[:, None] + 1e-9
        cv.quads(P, UV, rig.tid, (0.55 + 0.5 * np.abs(n @ LIGHT))[:, None] * np.array([1.06, 1.0, 0.92]))
    im = np.asarray(Image.fromarray((np.clip(cv.color, 0, 1) * 255).astype(np.uint8)).resize((W, H), Image.BOX)).copy()
    # the print's white border, a little yellowed
    paper = np.ones((H, W), bool)
    paper[BORDER:H - BORDER, BORDER:W - BORDER] = False
    im[paper] = (238, 229, 208)
    im[BORDER - 1, BORDER:W - BORDER] = im[H - 1] = im[:, W - 1] = (212, 200, 176)
    return Image.fromarray(im)


LOOKS = {'': face((0.35, 1), (1.2, 0.1), 1), '_left': face((0.2, 0.2), (0.9, 0.5), 1), '_right': face((0.2, 0.2), (0.5, 0.9), -1), '_empty': None}
out = []
for name, look in LOOKS.items():
    im = photo(look)
    im.save(os.path.join(HERE, '..', 'portrait%s.png' % name))
    out.append(im.resize((W * 4, H * 4), Image.NEAREST))
sheet = Image.new('RGB', (W * 8 + 8, H * 8 + 8), (20, 20, 24))
for i, im in enumerate(out):
    sheet.paste(im, ((i % 2) * (W * 4 + 8), (i // 2) * (H * 4 + 8)))
sheet.save(os.path.join(HERE, '..', 'portrait_sheet.png'))
