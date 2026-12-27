#!/usr/bin/env python3.11
"""Papon's phase-three form in poses, on his real model, the way the game moves him: a moment of one of his own clips, with client/BossFace's face over it
(its moods, lids, lips and wink) and client/BossModel.forearm's arms (one straight stick: he has no elbows). Posed in and exported from Blockbench.

    python3.11 tools/phase3_poses.py <out folder>                     the poses in P, a see-through picture each; the project tools/blockbench/papon_phase3.bbmodel
    python3.11 tools/phase3_poses.py <out folder> look clip,clip [n]  moments of those clips side by side, to pick from"""
import json
import math
import os
import re
import sys

import numpy as np
from PIL import Image, ImageDraw

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import finale_animatic as A
import finale_raster as R

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
ASSETS = os.path.join(ROOT, 'src/main/resources/assets/papon')
WINGS = [f'wing_{s}{n}' for s in 'rl' for n in ('', 2, 3, 4)]
TITLE = 'papon_phase3'


def moods():
    """BossFace.MOODS, read from the game's source: name -> lidR lidL cornerR cornerL browR browL tilt open width lean sweat eyes aside down."""
    out = {}
    for n, a, e in re.findall(r'MOODS\.put\("(\w+)", new Look\(([^)]*)\)(?:\.eyes\(([^)]*)\))?', open(f'{ROOT}/src/main/java/com/groid/papon/client/BossFace.java').read()):
        out[n] = [float(x.strip().rstrip('F')) for x in a.split(',')] + ([float(x.strip().rstrip('F')) for x in e.split(',')] if e else [1, 0, 0])
    return out


MOODS = moods()
RIG = A.Rig('papon_ascended', 'papon_ascended', 'papon_boss', R.Atlas())


def channels(clip, t, mood, wink=0, open=0, turn=(0, 0, 0), extra=None):
    """[rotation, position, scale] of every bone as keyed. open: his lips apart, px (his teeth show)."""
    i = RIG.index
    L = RIG.local('idle', 0)
    keyed = {n for n in RIG.anims[RIG.prefix + clip]['bones']}
    C = RIG.local(clip, t)
    for n in keyed & set(i):
        L[:, i[n]] = C[:, i[n]]
    L[1, :, 0] *= -1                                                              # Rig.local mirrors it
    W = RIG.local('a_wings_idle', 0)
    for n in WINGS:
        L[:, i[n]] = W[:, i[n]]
        L[1, i[n], 0] *= -1
    for n in ('blush', 'tears', 'sweat', 'blood', 'hand_blood'):
        L[2, i[n]] = 0
    lidr, lidl, cr, cl, br, bl, tilt, op, width, lean, _, eyes, _, _ = MOODS[mood]
    open *= op
    cr, cl = min(cr, 1.05), min(cl, 1.05)                                         # (in a still, a corner hooked higher than this hangs loose off his lip)
    L[1, i['lip_low'], 1] = -open                                                 # BossFace.mouth
    L[2, i['mouth_in'], 1] = max(.001, open - .2)
    L[2, i['teeth']] = min(max(open, 0), 1)
    L[2, i['tongue']] = .5 * min(max(open - .5, 0), 1)
    L[2, i['mouth'], 0] = width
    for n, up, side in (('mouth_corner_r', cr, -1), ('mouth_corner_l', cl, 1)):   # BossFace.corner
        L[1, i[n]] = [side * max(0, up) * .4, up * (1 - .25 * min(open, 2)) if up > 0 else up * (1 + .3 * min(open, 2)), 0]
        L[0, i[n]] = [0, 0, -side * up * 22]
    for n, a in (('lid_r', lidr), ('lid_l', max(lidl, wink))):                    # BossFace.lid
        L[2, i[n]] = [1, .2 + .47 * min(a, 1), 1] if a > .001 else 0
    for n in ('eye_r', 'eye_l'):
        L[2, i[n], 1] = eyes
    for n, up, k in (('brow_r', br, 1), ('brow_l', bl, -1)):                      # BossFace.brow
        L[1, i[n], 1] += max(-.3, up) + 3 * math.sin(math.radians(abs(tilt)))
        L[0, i[n], 2] += k * tilt
    L[0, i['body'], 2] += lean
    L[0, i['root']] += np.array(turn, float)
    for n, c in (extra or {}).items():
        for k, key in enumerate('rps'):
            if key in c:
                L[k, i[n]] = c[key]
    for s in 'rl':                                                                # BossModel.forearm: the arm is one stick, however long it is stretched
        m, f = i[f'arm_{s}_mesh'], i['fore_' + s]
        L[0, f], L[2, f] = 0, L[2, m]
        L[1, f] = L[1, m] - [0, (L[2, m, 1] - 1) * 4, 0]
    return L


def clip_json(L):
    return {'loop': True, 'animation_length': 1, 'bones': {b: {k: np.round(L[j, n], 3).tolist() for j, k in enumerate(('rotation', 'position', 'scale'))} for b, n in RIG.index.items()}}


Q, F = (-22, 22, -68), (0, 20, -72)            # from his right; straight on
P = {                                          # name: (clip, second, mood), face, where it is seen from
    'wink': (('p2_rose', 4.4, 'charm'), dict(wink=1), F),
    'wink_grin': (('p2_hype', 4.8, 'teeth'), dict(wink=1, open=1), F),
    'wink_guitar': (('p3_verdict', 3.7, 'charm'), dict(wink=1, open=.8), F),
    'wink_dip': (('p4_muchachas', 23.53, 'charm'), dict(wink=1, open=.7), F),
    'wink_come_on': (('p4_goodtime', 6.83, 'teeth'), dict(wink=1), Q),
    'smirk': (('p3_go', 1.86, 'smirk'), {}, F),
    'you': (('p3_go', 5.3, 'you'), dict(open=.8), Q),
    'evil_smile': (('p3_dance', 7.64, 'evil'), dict(open=1), F),
    'guitar': (('p3_verdict', .85, 'teeth'), dict(open=1), Q),
    'for_me': (('p2_hype', 8.63, 'thrill'), dict(open=1.6), F),
    'adored': (('p6_greet', 1.25, 'adored'), {}, F),
    'ta_da': (('p3_showcar', 10.81, 'proud'), dict(open=1), F),
}


def load(out, clips):
    """The model in a project of our own (used again if it is open), these clips in it."""
    import bb_mcp
    from bb_preview import ev
    af = f'{out}/{TITLE}.animation.json'
    json.dump({'format_version': '1.8.0', 'animations': clips}, open(af, 'w'))
    ev('var p = ModelProject.all.find(p => p.name == %s); if (p) p.select(); !!p' % json.dumps(TITLE))
    if ev('Project && Project.name == %s' % json.dumps(TITLE)).strip().endswith('true'):
        ev('Animation.all.slice().forEach(a => a.remove(false)); true')
    else:
        png = f'{ASSETS}/textures/entity/papon_ascended.png'
        w, h = Image.open(png).size
        bb_mcp.tool('create_project', {'name': TITLE, 'format': 'geckolib_model'})
        bb_mcp.tool('from_geo_json', {'geojson': f'{ASSETS}/geo/entity/papon_ascended.geo.json'})
        bb_mcp.tool('create_texture', {'name': TITLE + '.png', 'data': png, 'width': w, 'height': h})
        ev('Texture.all.forEach(t => t.use_as_default = true); Canvas.updateAll(); Project.name = %s; true' % json.dumps(TITLE))
    ev('Animator.loadFile({path: %s, content: require("fs").readFileSync(%s, "utf8")}); Animation.all.length' % (json.dumps(af), json.dumps(af)))


def picture(vid, name, eye, at):
    from bb_preview import ev, shot
    ev('var a = Animation.all.find(a => a.name == %s); a.select(); Timeline.setTime(0); Animator.preview(); true' % json.dumps(name))
    return shot(vid, eye, at)


def main():
    from bb_preview import ensure_view, ev
    out = os.path.abspath(sys.argv[1])
    os.makedirs(out, exist_ok=True)
    if len(sys.argv) > 2 and sys.argv[2] == 'look':
        n = int(sys.argv[4]) if len(sys.argv) > 4 else 8
        clips = sys.argv[3].split(',')
        at = [(c, RIG.channels(c)[0] * (k + .5) / n) for c in clips for k in range(n)]
        load(out, {'l%d' % j: clip_json(channels(c, t, 'charm')) for j, (c, t) in enumerate(at)})
        vid, s = ensure_view('pose_view', 260, 260), 260
        page = Image.new('RGB', (s * n, s * len(clips)), (46, 46, 52))
        d = ImageDraw.Draw(page)
        for j, (c, t) in enumerate(at):
            im = picture(vid, 'l%d' % j, [-22, 24, -80], [0, 15, 0]).resize((s, s), Image.LANCZOS)
            page.paste(im, (j % n * s, j // n * s), im)
            d.text((j % n * s + 4, j // n * s + 3), '%s %.2f' % (c, t), fill=(255, 220, 120))
        page.save(f'{out}/look.png')
        return
    load(out, {'animation.pose.' + n: clip_json(channels(*a, **k)) for n, (a, k, _) in P.items()})
    vid, tiles = ensure_view('pose_view', 1400, 1400), []
    for n, (_, _, eye) in P.items():
        t = picture(vid, 'animation.pose.' + n, [c * 1.35 for c in eye], [0, 15, 0])
        t = t.crop(t.getbbox())
        t.save(f'{out}/{n}.png')
        tiles.append(t)
    ev('require("fs").writeFileSync(%s, Codecs.project.compile()); true' % json.dumps(f'{ROOT}/tools/blockbench/{TITLE}.bbmodel'))
    s = 440
    page = Image.new('RGB', (s * 4, s * -(-len(tiles) // 4)), (46, 46, 52))
    for j, t in enumerate(tiles):
        t = t.copy()
        t.thumbnail((s - 20, s - 20), Image.LANCZOS)
        page.paste(t, (j % 4 * s + (s - t.width) // 2, j // 4 * s + (s - t.height) // 2), t)
    page.save(f'{out}/_check.png')


if __name__ == '__main__':
    main()
