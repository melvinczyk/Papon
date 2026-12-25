#!/usr/bin/env python3
"""The band close to, one at a time, as a scene has them (tools/fight_draw.sh --pose "wake:@0-99999" first): their hands, their instruments, their faces.
    python3.11 tools/band_view.py wake P2_WAKE:40,90 singer,trumpet_1 [out.jpg] [across] [side: degrees round to his left, 28]"""
import json
import math
import multiprocessing as mp
import os
import sys

import numpy as np
from PIL import Image, ImageDraw, ImageFont

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import fight_draw as D
import finale_animatic as F

ROLES = ('singer', 'trumpet_1', 'trumpet_2', 'trumpet_3', 'violin_1', 'violin_2', 'violin_3', 'guitar', 'vihuela', 'guitarron', 'coro_1', 'coro_2', 'coro_3')


def main():
    name, picks, who = sys.argv[1:4]
    out = sys.argv[4] if len(sys.argv) > 4 else 'build/fight/band.jpg'
    across = int(sys.argv[5]) if len(sys.argv) > 5 else 6
    side = float(sys.argv[6]) if len(sys.argv) > 6 else 28
    geo = os.path.join(D.DRAW, name + '_geo.bin')
    scene = json.load(open(os.path.join(D.DRAW, name + '.json')))
    D.SCENES[name] = scene, F.Poses(D.DRAW, name), np.memmap(geo, np.uint8, 'r') if os.path.getsize(geo) else b''
    at = {(f['key'], f['tick']): f for f in scene['frames']}
    frames, labels = [], []
    whos = ROLES if who == 'all' else who.split(',')
    for p in picks.split('/'):
        state, ticks = p.split(':')
        for t in ticks.split(','):
            for w in whos:
                f = dict(at[state, int(t)])
                b = f['band'][ROLES.index(w)]
                x, y, z, yaw, tall = b[0], b[1], b[2], b[3], 1.12 * D.ROLES[ROLES.index(w)][2]
                a = math.radians(yaw + side)
                far = 4.6 * tall
                f['band'] = [c if i == ROLES.index(w) else [c[0], -300] + c[2:] for i, c in enumerate(f['band'])]
                f['him'] = [f['him'][0], -300] + f['him'][2:]
                eye = [x - math.sin(a) * far, y + 1.45 * tall, z + math.cos(a) * far]
                f.update(eye=eye, aim=[x, y + 0.88 * tall, z], fov=33, roll=0, focus=0, flash=0, dim=0, blur=0, pov=False)
                frames.append(f)
                labels.append('%s %s @%s' % (w, state[3:], t))
    scene['frames'] = frames
    D.STOCK = D.Stock([name])
    size = (480, 216)
    if len(sys.argv) > 7:
        size = (800, 360)
    with mp.get_context('fork').Pool(6) as pool:
        got = sorted(pool.imap_unordered(D.shoot, [(name, i, size) for i in range(len(frames))], 1), key=lambda g: g[1])
    font = ImageFont.truetype('/System/Library/Fonts/Helvetica.ttc', 13)
    cut = size[1] * 11 // 10                                                    # (the middle of it: he is taller than he is wide)
    page = Image.new('RGB', (across * cut, -(-len(frames) // across) * (size[1] + 16)), 'white')
    for (_, i, im, _), l in zip(got, labels):
        x, y = i % across * cut, i // across * (size[1] + 16)
        page.paste(Image.fromarray(im).crop(((size[0] - cut) // 2, 0, (size[0] + cut) // 2, size[1])), (x, y + 16))
        ImageDraw.Draw(page).text((x + 3, y + 1), l, 'black', font)
    if page.width > 2000:
        page = page.resize((2000, page.height * 2000 // page.width), Image.LANCZOS)
    page.save(out, quality=88)
    print(out, page.size)


if __name__ == '__main__':
    main()
