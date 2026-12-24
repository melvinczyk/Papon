#!/usr/bin/env python3.11
"""Storyboards of the fight's cutscenes, before anything is animated: stills posed by hand on the real rigs in the real set. No game, no simulator.

    python3.11 tools/fight_board.py truck            build/fight/board_truck.jpg
    python3.11 tools/fight_board.py truck 4 9        those panels, big: build/fight/board_truck_<n>.png

A panel: the camera, who stands where in what pose with what face, the words under it. Faces are client/BossFace's looks in its own terms (LOOKS), so
what is approved here goes into its MOODS as it is. Script: docs/superpowers/specs/2026-12-23-fight-cutscenes-design.md."""
import os
import sys

import fight_draw as D  # first: one thread a picture
import finale_animatic as F
import numpy as np
from PIL import Image, ImageDraw, ImageFont

R = D.R
FONT = '/System/Library/Fonts/Helvetica.ttc'

# lids r/l (0 open .. 1 shut), mouth corners r/l (px, + up), brows r/l lifted, tilt (+ scowl), mouth open (px), wide, teeth, eyes (1 as painted), aside, down
LOOKS = {
    'hum':      dict(lid=(.35, .35), corner=(.9, .9), brow=(.8, .8), tilt=-6, eyes=1, down=.6),
    'halfdrop': dict(lid=(.1, .1), corner=(-.5, .9), brow=(.2, .8), tilt=0, eyes=1.1, down=.6),
    'blank':    dict(lid=(.15, .15), corner=(-.4, -.4), brow=(-.2, -.2), tilt=4, eyes=.9),
    'sweet':    dict(lid=(.45, .45), corner=(1.3, 1.3), brow=(1.3, 1.3), tilt=-12, eyes=.9, open=.9, teeth=1),
    'glare':    dict(lid=(.4, .4), corner=(-.8, -.8), brow=(-.3, -.3), tilt=18, eyes=.6),
    'shout':    dict(lid=(0, 0), corner=(-.4, -.4), brow=(.6, .6), tilt=20, open=2.6, wide=1.25, teeth=1, eyes=1.5),
    'proud':    dict(lid=(.3, .3), corner=(1.2, 1.2), brow=(.2, 1.4), tilt=6, open=1.9, wide=1.15, teeth=1, eyes=1),
    'frozen':   dict(lid=(0, 0), corner=(1.2, 1.2), brow=(.2, 1.4), tilt=6, open=.6, wide=1.15, teeth=1, eyes=1.2, aside=1, down=.6),
    'well':     dict(lid=(.45, .2), corner=(-.2, .3), brow=(-.2, 1.3), tilt=0, open=.6, wide=.8, eyes=.9, aside=-1),
    'manager':  dict(lid=(0, 0), corner=(1.3, 1.3), brow=(1.4, 1.4), tilt=4, open=2.3, wide=1.2, teeth=1, eyes=1.4),
}


def looks(L, ix, name):
    k = LOOKS[name]
    op = k.get('open', 0)

    def put(ch, bone, i, v):
        L[ch, ix[bone], i] = v
    for s, side, e in ((0, -1, 'r'), (1, 1, 'l')):
        lid = k['lid'][s]
        L[2, ix['lid_' + e]] = [1, .2 + .47 * lid, 1] if lid > .001 else 0
        up = k['corner'][s]
        put(1, 'mouth_corner_' + e, 1, up * (1 - .25 * min(op, 2)) if up > 0 else up * (1 + .3 * min(op, 2)))
        put(1, 'mouth_corner_' + e, 0, side * max(0, up) * .4)
        put(0, 'mouth_corner_' + e, 2, -side * up * 22)
        put(1, 'brow_' + e, 1, max(-.3, k['brow'][s]) + 3 * np.sin(np.radians(abs(k['tilt']))))
        put(0, 'brow_' + e, 2, -side * k['tilt'])
        put(1, 'eye_' + e, 0, k.get('aside', 0))
        put(1, 'eye_' + e, 1, -k.get('down', 0))
        put(2, 'eye_' + e, 1, k['eyes'])
    put(1, 'lip_low', 1, -op)
    put(2, 'mouth_in', 1, max(.001, op - .2))
    L[2, ix['teeth']] = min(1, op) * k.get('teeth', 0)
    L[2, ix['tongue']] = max(0, min(1, op - .5)) * .5
    put(2, 'mouth', 0, k.get('wide', 1))


class Board(D.Picture):
    """One panel. {@code people}: (kind, at, yaw, {bone: (rx, ry, rz)}, options)."""

    def __init__(self, stock, scene, p, W, H):
        eye, aim, fov = p['cam'][:3]
        fr = dict(eye=eye, aim=aim, fov=fov, roll=p.get('roll', 0), night=0, lit=1, key=scene, form=0, dead=False, clear=1, moonlit=0, fog=0, flash=0, dim=0, blur=0,
                  bokeh=p.get('bokeh', 0), focus=float(np.linalg.norm(np.subtract(aim, eye))), tint=0, vignette=p.get('vignette', 0), vignetteColor=p.get('ink', 0))
        super().__init__(stock, {'scene': scene}, fr, None, W, H)
        self.p = p

    def body(self, geo, clip, secs, at, yaw, scale, rot, face=None, tid=None, glow=None, only=None, pos=None):
        rig = self.k.rigs[geo]
        L = rig.local(clip, secs)
        for n, r in rot.items():
            if n in rig.index:
                L[0, rig.index[n]] = r
        for n, r in (pos or {}).items():
            if n in rig.index:
                L[1, rig.index[n]] = r
        if face:
            looks(L, rig.index, face)
        hide = np.zeros(len(rig.names), bool)
        M, vis = R.hierarchy(rig.parent, rig.pivot, L[0] + rig.rest, L[1], L[2], hide)
        if only is not None:
            vis = np.array([n in only for n in rig.names])
        P, UV, sh = rig.world(F.T(*at) @ F.Ry(180 - yaw) @ F.S(scale), M, vis)
        rgb = np.clip((0.4 + 0.6 * sh)[:, None] * self.lit((at[0], at[1] + 1, at[2]), 12 if geo in ('papon_boss', 'taco_vendor') else 0), 0, 1)
        self.cv.quads(P, UV, rig.tid if tid is None else tid, rgb)
        if glow is not None:
            self.cv.quads(P, UV, glow, np.ones((len(P), 3)))

    def steve(self, at, yaw):
        E = F.T(*at) @ F.Ry(180 - yaw) @ F.S(0.9375 / 16) @ F.MIR
        P = np.ascontiguousarray(self.k.steve[0] @ E[:3, :3].T + E[:3, 3])
        self.cv.quads(P, self.k.steve[1], self.k.tex['steve'], (0.4 + 0.6 * R.shades(P))[:, None] * self.lit((at[0], at[1] + 1, at[2])))

    def people(self):
        for kind, at, yaw, rot, o in self.p['people']:
            if kind == 'you':
                self.steve(at, yaw)
            elif kind == 'small':
                self.body('wandering_papon', o.get('clip', 'queue_idle'), o.get('secs', 0), at, yaw, 1.0, rot, pos=o.get('pos'))
            else:                                   # the cook: the boss's body and face, and over it what the disguise is made of
                self.body('papon_boss', 'idle', 0, at, yaw, 1.5, rot, o['face'], self.k.tex['papon_boss'], self.k.glow.get('papon_boss'),
                          pos={n: v for n, v in o.get('pos', {}).items() if n.startswith(('arm', 'leg'))})
                L = {'torso': rot.get('torso', (6, 4, 0)), **rot}
                worn = [n for n in ('toque', 'mustache', 'fraud_coupon') if n in o.get('worn', ())]
                # the mustache goes with the mouth: down on the side the smile leaves, up out of the way of a shout
                f = LOOKS[o['face']]
                (r, l), up = f['corner'], f.get('open', 0)
                pos = {'mustache': (0, .7 * up + .4 * (r + l) / 2, 0), **o.get('pos', {})}
                L.setdefault('mustache', (0, 0, 7 * (r - l)))
                self.body('taco_vendor', '', 0, at, yaw, 1.5, L, only=worn, pos=pos)

    def draw(self):
        self.sky()
        self.stage()
        self.people()
        c = np.clip(self.grade(), 0, 1)
        b = int(self.H * D.BAR)
        c[:b] = c[self.H - b:] = 0
        return Image.fromarray((c * 255).astype(np.uint8))


# ------------------------------------------------------------------ the truck: he in the window (0 1 -3), the line straight out along +z

COOK, SMALL, YOU = (0, 1, -2.6), (0, 0, 0.9), (0.2, 0, 3.0)
DISGUISE, HOLDS = ('toque', 'mustache'), ('toque', 'mustache', 'fraud_coupon')
READS = {'torso': (8, 0, 0), 'arm_l': (-112, 34, 0), 'arm_r': (0, 0, 8)}


def cook(face, rot, worn=(), at=COOK, yaw=0, **o):
    return 'cook', at, yaw, {'torso': (0, 0, 0), 'arm_r': (0, 0, 6), 'arm_l': (0, 0, -6), **rot}, dict(face=face, worn=worn, **o)


def small(rot=None, yaw=180, at=SMALL, **o):
    return 'small', at, yaw, rot or {}, o


def you(at=YOU, yaw=180):
    return 'you', at, yaw, {}, {}


FACE = (0, 2.55, -1.4)
# his arms do not reach past his own belly: he points as he does everything else with them, side on, the arm straight out from the shoulder
POINTS = {'torso': (0, 0, 0), 'arm_r': (0, 0, 6), 'arm_l': (0, 0, -92)}
TILT = {'torso': (-10, 0, 13), 'arm_r': (0, 0, 4), 'arm_l': (0, 0, -4)}      # all of him from the hips (his arms hang from the torso, not the body)
POSE = {'torso': (-8, 0, 0), 'arm_r': (-20, 0, 118), 'arm_l': (-20, 0, -118)}

UP, COUNTER = (0, 1.3, -2.4), (0, 1.5, -0.7)             # on his toes; up on the counter

BOARDS = {'truck': [
    dict(cam=((6.5, 2.6, 8.5), (0, 2.2, -1), 48), people=[cook('hum', READS, HOLDS), small(), you()],
         note='1. The end of a quiet line. He hums over the coupon.'),
    dict(cam=((1.1, 2.1, 2.6), (0, 2.6, -2), 46), people=[cook('hum', READS, HOLDS), small()], say='A coupon? Let me see...', note='2. Over the little one, up at the window.'),
    dict(cam=((0.35, 2.75, 1.5), FACE, 40), people=[cook('halfdrop', READS, HOLDS)], note='3. The humming stops. Half of his smile drops...'),
    dict(cam=((0.3, 2.75, 1.2), FACE, 38), people=[cook('blank', READS, HOLDS)], note='4. ...then the other half. He knows what it is made of.'),
    dict(cam=((1.3, 1.9, 1.5), (0.0, 2.15, -1.6), 48), people=[cook('sweet', {'torso': (28, 0, 0), 'arm_l': (-60, 0, -10), 'arm_r': (-60, 0, 10)}, DISGUISE), small()],
         say='Paponcito... where did you get this?', note='5. He leans right down to him. Far too sweet.'),
    dict(cam=((-4.3, 1.7, 2.6), (0.1, 1.45, 0.9), 44), people=[cook('sweet', {'torso': (16, 0, 0)}, DISGUISE), small({**POINTS, 'torso': (-5, 0, 3)}, yaw=78), you((0.2, 0, 2.9))], note='6. The little one turns, shaking, and points at you.'),
    dict(cam=((1.75, 3.0, -4.0), (0.35, 1.5, 2.0), 50), people=[cook('blank', {}, DISGUISE), small(POINTS, yaw=110), you()], note='7. From behind him: one long look down the line.'),
    dict(cam=((0, 2.75, 0.1), (0, 2.72, -1.4), 32), people=[cook('glare', {'torso': (6, 0, 0)}, DISGUISE)], vignette=.55, note='8. Only his eyes. He holds it too long.'),
    dict(cam=((0.15, 2.3, 0.55), (0, 2.6, -1.4), 58), roll=6, people=[cook('shout', {'torso': (6, 0, 0), 'arm_r': (-95, 0, 14)}, DISGUISE, at=UP)], say='...FRAUD!!!', note='9. Crash zoom. The truck shakes.'),
    dict(cam=((-0.9, 2.3, 2.4), (0.1, 3.2, -1.6), 56), roll=-4,
         people=[cook('shout', {'torso': (-10, 0, -4), 'arm_r': (-165, 0, 30), 'arm_l': (-120, 0, -40), 'toque': (30, 20, -40), 'mustache': (0, 0, -40)}, DISGUISE, pos={'toque': (-15, -3, -9), 'mustache': (13, 5, -12)}, at=UP)],
         note='10. Hat and mustache off in one pull, thrown at the lens.'),
    dict(cam=((0.5, 0.9, 3.6), (0, 2.6, -0.7), 56), people=[cook('proud', POSE, at=COUNTER)], say='Do you even know who I AM?!', note='11. Up on the counter, to you. The biggest pose he has.'),
    dict(cam=((0.35, 2.2, -0.1), (0.15, 1.0, 2.6), 46), people=[small(TILT, at=(0, 0, 2.4), pos={'torso': (0, -2, 0)}), you((1.1, 0, 4.3))], say='...¿el chef?', who='Paponcito', note='12. The little one tilts his head.'),
    dict(cam=((0.5, 0.9, 3.6), (0, 2.6, -0.7), 56), people=[cook('frozen', POSE, at=COUNTER)], note='13. Shot 11 again. The pose does not move. His eyes do. Two full seconds.'),
    dict(cam=((0.4, 2.6, 3.0), (0, 3.0, -0.7), 47), people=[cook('well', {'arm_r': (-10, 0, 14), 'arm_l': (-10, 0, -14)}, at=COUNTER)], say='...Well. Yes.', note='14. The arms come down.'),
    dict(cam=((0.5, 1.9, 3.4), (0, 2.85, -0.7), 54), people=[cook('manager', {'torso': (-4, 0, 0), 'arm_r': (0, 0, 150), 'arm_l': (0, 0, -30)}, at=COUNTER, pos={'arm_r': (3, 8, -3)})], say='...And the MANAGER!', note='15. One hand goes up.'),
    dict(cam=((2.4, 0.5, 5.2), (0, 3.2, 1.0), 62), roll=-7, people=[cook('shout', {'torso': (18, 0, 0), 'arm_r': (-150, 0, 26), 'arm_l': (-150, 0, -26), 'leg_r': (40, 0, 0), 'leg_l': (-30, 0, 0)}, at=(0, 2.9, 1.2)), small(at=(-1.3, 0, 1.3), yaw=150), you()],
         note='16. Out through the window, over your head. The fight.'),
]}
SETS = {'truck': 'truck'}


def panel(stock, name, i, w):
    p = BOARDS[name][i]
    h = w * 9 // 16
    b = Board(stock, SETS[name], p, w * D.AA, h * D.AA)
    im = b.draw().resize((w, h), Image.LANCZOS)
    d, f = ImageDraw.Draw(im), ImageFont.truetype(FONT, h // 21)
    if 'say' in p:
        who, y = p.get('who', 'Papon') + ': ', h * (1 - D.BAR) + h * .025
        x = (w - d.textlength(who + p['say'], f)) / 2
        d.text((x, y), who, (255, 190, 60), f)
        d.text((x + d.textlength(who, f), y), p['say'], (255, 255, 255), f)
    return im


def main():
    name, picks = sys.argv[1], [int(a) - 1 for a in sys.argv[2:]]
    stock = D.Stock([SETS[name]])
    if picks:
        for i in picks:
            out = os.path.join(D.OUT, 'board_%s_%d.png' % (name, i + 1))
            panel(stock, name, i, 1120).save(out)
            print(out)
        return
    w, top, n = 560, 26, len(BOARDS[name])
    h, cols = w * 9 // 16, 3
    page = Image.new('RGB', (cols * (w + 8) + 8, (n + cols - 1) // cols * (h + top + 8) + 8), (24, 22, 20))
    d, f = ImageDraw.Draw(page), ImageFont.truetype(FONT, 15)
    for i, p in enumerate(BOARDS[name]):
        x, y = 8 + i % cols * (w + 8), 8 + i // cols * (h + top + 8)
        page.paste(panel(stock, name, i, w), (x, y))
        d.text((x + 4, y + h + 5), p['note'], (235, 225, 205), f)
    out = os.path.join(D.OUT, 'board_%s.jpg' % name)
    page.save(out, quality=90)
    print(out)


if __name__ == '__main__':
    main()
