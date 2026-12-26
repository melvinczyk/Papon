"""Faces that move for the ones in line who had theirs painted on (2026-12-26, the user: "make sure Papon's eyes and mouth and everything is animated even in
this stage"): Don Pollo, Reviewbrah, Gerbin. Called by gen_customers.py and gen_gerbin.py; moved every frame by client/NpcFace. The names are the boss's
(gen_vendor.face_rig, which the Papons in line wear whole):
  eye_r / eye_l       the pupil, on a white two pixels wide: it slides across it
  lid_r / lid_l       hinged on the top of the eye: scale Y 0 open, 1 shut
  brow_r / brow_l
  mouth > lip_up, mouth_in, teeth, lip_low > tongue, mouth_corner_r / _l
At rest it is the face each always had, pixel for pixel. Painted into rows 104 and down (wares.py keeps off them)."""
from geo_util import Packer, bone

ROW = 104


def _sheet(m):
    p = Packer(128, 128)
    p.y = ROW
    if hasattr(m, 'packers'): m.packers, m.offsets = [p], [(0, 0)]
    else: m.packer = p


def eyes(m, x, y, z, white, pupil, lid, lash=None, brow=None, brow_w=0, brow_y=None):
    """Pupils a pixel wide, the inner of each eye's two pixels (`x`: how far from the middle the eye's inner edge is)."""
    for side, s in (('r', -1), ('l', 1)):
        a = s * x if s > 0 else -x - 1                      # the pupil's left edge
        out = min(a, a + s)                                 # the whole eye's
        m.add(bone('eye_' + side, [a + .5, y + .5, z], 'head', [m.box([a, y, z - .03], [1, 1, 1], pupil, noise=0)]))
        under = (lambda p, f: [p.put(q, int(f['front'][3]) - 1, lash) for q in range(int(f['front'][0]), int(f['front'][2]))]) if lash else None
        m.add(bone('lid_' + side, [out + 1, y + 1, z], 'head', [m.box([out, y, z - .06], [2, 1, 1], lid, noise=.03, extra=under)]))
        if brow:
            b = out - 1 if brow_w == 3 and s > 0 else out       # (three wide: the third over the nose)
            m.add(bone('brow_' + side, [b + brow_w / 2, brow_y + .5, z], 'head', [m.box([b, brow_y, z - .1], [brow_w, 1, 1], brow, noise=.03)]))


def don_pollo(m, skin, beard, teeth):
    """His grin stays a grin: the upper row holds, the lower one goes down with his beard."""
    _sheet(m)
    z = -5
    eyes(m, 2, 27, z, None, (28, 20, 18), tuple(int(c * .86) for c in skin), brow=beard, brow_w=3, brow_y=28)
    m.add(bone('mouth', [0, 23, z], 'head'))
    m.add(bone('mouth_in', [0, 23, z], 'mouth', [m.box([-3, 22, z - .04], [6, 1, 1], (58, 18, 18), noise=.04)]))
    m.add(bone('teeth', [0, 24, z], 'mouth', [m.box([-3, 23, z - .10], [6, 1, 1], teeth, noise=.03)]))
    chin = lambda p, f: [p.put(int(f['front'][0]) + q, int(f['front'][1]), teeth, .03) for q in range(1, 5)]
    m.add(bone('lip_low', [0, 23, z], 'mouth', [m.box([-3, 21.03, z - .12], [6, 2, 1], beard, noise=.05, extra=chin)]))
    m.add(bone('tongue', [0, 23, z], 'lip_low', [m.box([-1.5, 22.7, z - .08], [3, 1, 1], (196, 82, 92), noise=.04)]))
    for side, x in (('r', -3), ('l', 2)):
        m.add(bone('mouth_corner_' + side, [x + .5, 23.5, z], 'mouth', [m.box([x, 23, z - .14], [1, 1, 1], teeth, noise=0)]))


def reviewbrah(m, skin, brow, lip):
    _sheet(m)
    z = -4
    eyes(m, 1, 28, z, None, (84, 110, 130), tuple(int(c * .9) for c in skin), brow=brow, brow_w=2, brow_y=29)
    m.add(bone('mouth', [0, 24.5, z], 'head'))
    m.add(bone('lip_up', [0, 24.5, z], 'mouth', [m.box([-2, 24, z - .16], [4, 1, 1], lip, noise=.03)]))
    m.add(bone('mouth_in', [0, 24, z], 'mouth', [m.box([-1.5, 23, z - .06], [3, 1, 1], (56, 20, 20), noise=.04)]))
    m.add(bone('teeth', [0, 24, z], 'mouth', [m.box([-1.5, 23.5, z - .10], [3, 1, 1], (238, 236, 228), noise=.02)]))
    m.add(bone('lip_low', [0, 24, z], 'mouth', [m.box([-1.5, 23.8, z - .15], [3, 1, 1], tuple(int(c * .9) for c in lip), noise=.03)]))
    m.add(bone('tongue', [0, 23.5, z], 'lip_low', [m.box([-1, 23.9, z - .08], [2, 1, 1], (196, 82, 92), noise=.04)]))
    for side, x in (('r', -2), ('l', 1)):
        m.add(bone('mouth_corner_' + side, [x + .5, 24.5, z], 'mouth', [m.box([x, 24, z - .18], [1, 1, 1], lip, noise=0)]))


def gerbin(m):
    """A little devil's: yellow eyes, black pupils, and a jaw under his snout (inside it while it is shut)."""
    _sheet(m)
    for x in (6, 11): m.p.put(x, 9, (0xff, 0xd6, 0x77))
    for x in (7, 10): m.p.put(x, 9, (0xe8, 0xb4, 0x50))
    eyes(m, 1, 18, -3, None, (0, 0, 0), (0x2c, 0x29, 0x2c), lash=(0x18, 0x16, 0x18))
    pink = lambda p, f: p.fill(f['top'], (176, 74, 84), .05)
    m.add(bone('jaw', [0, 15.6, -3], 'head', [m.box([-.9, 15.02, -4.9], [1.8, .6, 1.9], (0x28, 0x25, 0x27), noise=.05, extra=pink)]))
