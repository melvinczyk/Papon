#!/usr/bin/env python3
"""The finale's mourners (docs/FINALE.md, Act I): a customer Papon (gen_vendor.customer_papon: hats, the taco in the right fist)
with a face that acts, driven every frame by finale/OfrendaFace (client/FinaleFace), never by an animation:

  eye_r / eye_l, lid_r / lid_l,      the boss's face rig (gen_vendor.face_rig): eyes that move and widen, lids that blink and
  mouth > lip_up, lip_low, ...       droop, the lip rig that opens for a wail and syncs a scream, its corners up or down
  tear_r / tear_l                    a stream down each cheek, pivoted under the eye: scaled Y from 0 (dry) to 1 (to the chin)
  gush_r / gush_l                    cartoon fountain tears: an arc of drops out of the outer corner of each eye, shown (scale 1)
                                     while it howls
  candle                             a candle held in both hands at the chest (the procession), its flame a brighter cube

  python3.11 tools/gen_finale_mourner.py      -> geo/entity/finale_mourner.geo.json, textures/entity/finale_mourner.png,
                                                textures/entity/finale_ghost.png

His ghost wears papon_ascended's texture with its eyes given back (finale_ghost.png): the Ascended form paints its eye cubes solid
white (they glow in the fight), which left the ghost no pupils to look, roll or wink with. Here they are the vendor's: dark, a glint.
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
        m.box([-0.6, 14.5, -12.6], [1.2, 2.0, 1.2], FLAME, noise=0.02,
              extra=lambda p, f: [p.put(int(f[k][0]), int(f[k][1]) + 1, FLAME_HI) for k in ('front', 'back', 'right', 'left')]),
        # a drip-tray of a hand-cupped paper collar
        m.box([-1.6, 8.5, -13.6], [3.2, 0.5, 3.2], (230, 210, 170), noise=0.05),
    ]))


def mourner():
    m = Model('finale_mourner', 77)
    customer_papon(m)
    face_rig(m)
    tears(m)
    candle(m)
    return m.save()


def ghost_texture():
    import json, os
    from PIL import Image
    assets = os.path.join(os.path.dirname(__file__), '..', 'src', 'main', 'resources', 'assets', 'papon')
    geo = json.load(open(os.path.join(assets, 'geo/entity/papon_ascended.geo.json')))['minecraft:geometry'][0]
    im = Image.open(os.path.join(assets, 'textures/entity/papon_ascended.png')).convert('RGBA')
    k = im.width // geo['description']['texture_width']
    for b in geo['bones']:
        if b['name'] not in ('eye_r', 'eye_l'):
            continue
        for c in b['cubes']:
            (u, v), (w, h, d) = c['uv'], c['size']
            w, h, d = int(round(w)), int(round(h)), int(round(d))
            # the whole box dark (gen_vendor.face_rig's eye colour), a glint in the middle of its front
            for x in range(u * k, (u + 2 * (d + w)) * k):
                for y in range(v * k, (v + d + h) * k):
                    im.putpixel((x, y), (0x34, 0x29, 0x18, 255))
            gx, gy = (u + d + w // 2) * k, (v + d) * k
            for x in range(gx, gx + k):
                for y in range(gy, gy + h * k):
                    im.putpixel((x, y), (255, 255, 255, 255))
    out = os.path.join(assets, 'textures/entity/finale_ghost.png')
    im.save(out)
    return out


if __name__ == '__main__':
    print(mourner())
    print(ghost_texture())
