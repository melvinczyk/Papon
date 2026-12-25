"""Cameras side by side on a moment of a fight scene, without touching the game's own: what is already drawn (tools/fight_draw.sh guardian:P4_BOW@0-9999) seen from others.
    python3.11 tools/fight_try.py guardian moments.json [out.jpg] [across]
    python3.11 tools/fight_try.py guardian every=12 [out.jpg] [across]      every twelfth tick of what is posed (tools/fight_draw.sh --pose guardian:P4_BOW@0-9999), as it is
moments.json: a list of [state, tick, label, [eye xyz], [aim xyz], fov, roll?], places the bowl's own; an eye of null is the game's. Any number of ticks: [state, [t, t], ...]."""
import json, os, sys
import multiprocessing as mp
import numpy as np
from PIL import Image, ImageDraw, ImageFont
import fight_draw as D
import finale_animatic as F


def main():
    name, path = sys.argv[1:3]
    out = sys.argv[3] if len(sys.argv) > 3 else 'build/fight/try.jpg'
    across = int(sys.argv[4]) if len(sys.argv) > 4 else 4
    geo = os.path.join(D.DRAW, name + '_geo.bin')
    scene = json.load(open(os.path.join(D.DRAW, name + '.json')))
    D.SCENES[name] = scene, F.Poses(D.DRAW, name), np.memmap(geo, np.uint8, 'r') if os.path.getsize(geo) else b''
    at = {(f['key'], f['tick']): f for f in scene['frames']}
    frames, labels = [], []
    for state, ticks, label, eye, aim, fov, *more in [[f['key'], f['tick'], f['take'][4:], None, None, 0] for f in scene['frames'][::int(path[6:])]] if path.startswith('every=') else json.load(open(path)):
        for t in ticks if isinstance(ticks, list) else [ticks]:
            f = dict(at[state, t])
            if eye is not None:
                f.update(eye=eye, aim=aim, fov=fov, roll=more[0] if more else 0, focus=0, flash=0, dim=0, blur=0, pov=False)
            frames.append(f)
            labels.append('%s @%d %s' % (state, t, label))
    scene['frames'] = frames
    D.STOCK = D.Stock([name])
    size = (480, 216) if path.startswith('every=') else (640, 288)
    with mp.get_context('fork').Pool(6) as pool:
        got = sorted(pool.imap_unordered(D.shoot, [(name, i, size) for i in range(len(frames))], 1), key=lambda g: g[1])
    font = ImageFont.truetype('/System/Library/Fonts/Helvetica.ttc', 15)
    page = Image.new('RGB', (across * size[0], -(-len(frames) // across) * (size[1] + 20)), 'white')
    for (_, i, im, _), l in zip(got, labels):
        x, y = i % across * size[0], i // across * (size[1] + 20)
        page.paste(Image.fromarray(im), (x, y + 20))
        ImageDraw.Draw(page).text((x + 4, y + 2), l, 'black', font)
    if page.width > 2000:
        page = page.resize((2000, page.height * 2000 // page.width), Image.LANCZOS)
    page.save(out, quality=88)
    print(out, page.size)


if __name__ == '__main__':
    main()
