#!/usr/bin/env python3
"""The finale's mourners (docs/FINALE.md, Act I): a customer Papon (gen_vendor.customer_papon: hats, the taco in the right fist)
with a face that acts, driven every frame by finale/OfrendaFace (client/FinaleFace), never by an animation:

  eye_r / eye_l, lid_r / lid_l,      the boss's face rig (gen_vendor.face_rig): eyes that move and widen, lids that blink and
  mouth > lip_up, lip_low, ...       droop, the lip rig that opens for a wail and syncs a scream, its corners up or down
  tear_r / tear_l                    a stream down each cheek, pivoted under the eye: scaled Y from 0 (dry) to 1 (to the chin)
  gush_r / gush_l                    cartoon fountain tears: an arc of drops out of the outer corner of each eye, shown (scale 1)
                                     while it howls
  lady                               the muchachas' skirt, marigolds and lashes (Act IV, hat 3; hidden on everyone else)
  candle                             a candle held in both hands at the chest (the procession), its flame a bone of its own (hidden once it is blown out)

  python3.11 tools/gen_finale_mourner.py      -> geo/entity/finale_mourner.geo.json, textures/entity/finale_mourner.png

His ghost is tools/gen_finale_ghost.py.
"""
from gen_vendor import Model, customer_papon, face_rig
from geo_util import bone

TEAR = (132, 196, 255)
TEAR_HI = (214, 240, 255)
WAX = (238, 226, 196)
FLAME = (255, 214, 92)
FLAME_HI = (255, 250, 214)


def tears(m):
    shine = lambda p, f: p.put(int(f['front'][0]), int(f['front'][1]), TEAR_HI)
    for side, x in (('r', -6), ('l', 5)):
        # the stream: from under the eye (y 18.5) down the cheek past the mouth's corner to the chin
        m.add(bone('tear_' + side, [x + 0.5, 18.5, -8], 'body', [m.box([x, 8.5, -8.16], [1, 10, 1], TEAR, extra=shine, noise=0.05)]))
        # the fountain: drops arcing out of the eye's outer corner (gush_r out to -x, gush_l to +x)
        s = -1 if side == 'r' else 1
        ox = -7.5 if side == 'r' else 6.5
        drops = []
        for k, (dx, dy, size) in enumerate(((1.0, 0.6, 1.2), (2.6, 0.9, 1.3), (4.2, 0.4, 1.4), (5.6, -0.8, 1.4), (6.6, -2.6, 1.3))):
            cx = ox + 0.5 + s * dx
            drops.append(m.box([cx - size / 2, 19 + dy - size / 2, -8.6 - size / 2], [size, size, size], TEAR, extra=shine, noise=0.05))
        m.add(bone('gush_' + side, [ox + 0.5, 19, -8.2], 'body', drops))


def candle(m):
    m.add(bone('candle', [0, 12, -12], 'body', [
        m.box([-1, 8, -13], [2, 6, 2], WAX, noise=0.04),
        m.box([-0.25, 14, -12.25], [0.5, 0.5, 0.5], (40, 30, 24)),
        # a drip-tray of a hand-cupped paper collar
        m.box([-1.6, 8.5, -13.6], [3.2, 0.5, 3.2], (230, 210, 170), noise=0.05),
    ]))
    m.add(bone('flame', [0, 14.5, -12], 'candle', [m.box([-0.6, 14.5, -12.6], [1.2, 2.0, 1.2], FLAME, noise=0.02,
              extra=lambda p, f: [p.put(int(f[k][0]), int(f[k][1]) + 1, FLAME_HI) for k in ('front', 'back', 'right', 'left')])]))


PINK, PINK_DK, ROSE = (226, 52, 128), (176, 30, 96), (240, 132, 128)
RIBBONS = ((255, 206, 64), (64, 186, 172), (250, 246, 236))
MARIGOLD, MARIGOLD_DK, LEAF = (250, 150, 28), (214, 96, 16), (74, 132, 54)


def tier(ribbon):
    """A tier of the skirt: folds, a ribbon along its foot."""
    def paint(p, f):
        for s in ('front', 'back', 'left', 'right'):
            x0, y0, x1, y1 = (int(n) for n in f[s])
            for x in range(x0, x1):
                if (x - x0) % 4 == 3:                       # the folds
                    for y in range(y0, y1):
                        p.put(x, y, PINK_DK, 0.04)
                p.put(x, y1 - 1, ribbon, 0.03)
    return paint


def petals(p, f):
    for r in f.values():
        x0, y0, x1, y1 = (int(n) for n in r)
        for x in range(x0, x1):
            for y in range(y0, y1):
                if (x + y) % 2:
                    p.put(x, y, MARIGOLD_DK, 0.06)


def crown(m, rose=False):
    """The marigolds and their leaves ({@code rose}: a gap left over her left eye for one)."""
    cubes = []
    for x, y, z, s in ((-7.5, 23, -8.6, 3), (-4, 23.8, -9, 3), (-0.5, 24.2, -9.2, 4), (4, 23.8, -9, 3), (7, 23, -8.6, 3), (-8.6, 23, -4, 3), (8.6, 23, -4, 3)):
        if not (rose and x == 7):
            cubes.append(m.box([x - s / 2, y, z], [s, s, s], MARIGOLD, extra=petals, noise=0.06))
    return cubes + [m.box([-9.4, 23.4, -8.4], [2, 1, 6], LEAF, noise=0.08), m.box([7.4, 23.4, -8.4], [2, 1, 6], LEAF, noise=0.08)]


def makeup(m):
    """Rosy cheeks, and lashes flicked out and up at the outer corners."""
    cubes = []
    for s in (-1, 1):
        cubes.append(m.box([s * 5.5 - 1, 14.5, -8.1], [2, 1, 1], ROSE, noise=0.03))
        for k in range(2):
            cubes.append(m.box([s * (7.2 + 0.7 * k) - 0.4, 19.7 + 0.6 * k, -8.3], [0.8, 0.8, 0.8], (34, 24, 20), noise=0))
    return cubes


def lady(m):
    """The muchachas at the bar (Act IV, hat 3): a tiered folklorico skirt with ribbon bands, a crown of marigolds, lashes and rosy cheeks
    (gen_salsa.py dresses phase four's in the same)."""
    skirt = [m.box([-8.5, 6, -8.5], [17, 2, 17], PINK, extra=tier(RIBBONS[0]), noise=0.05),
             m.box([-9.5, 4, -9.5], [19, 2, 19], PINK, extra=tier(RIBBONS[1]), noise=0.05),
             m.box([-11, 2, -11], [22, 2, 22], PINK, extra=tier(RIBBONS[2]), noise=0.05)]
    m.add(bone('lady', [0, 4, 0], 'body', skirt + crown(m) + makeup(m)))


def mourner():
    m = Model('finale_mourner', 77, tex=256)
    customer_papon(m)
    face_rig(m)
    tears(m)
    candle(m)
    lady(m)
    return m.save()


if __name__ == '__main__':
    print(mourner())
    import wares
    wares.patch('finale_mourner')
