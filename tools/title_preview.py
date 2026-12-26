"""The title cards moving (client/TitleCard), over the shots they are in. python3.11 tools/title_preview.py [outdir]: a clip and a strip of each.
Backgrounds: build/fight/cards_bg/<card>_%03d.png, a tick each (missing: plain). First: CardDraw (tools/title_preview.sh)."""
import glob
import json
import math
import os
import subprocess
import sys
from multiprocessing import Pool

import numpy as np
from PIL import Image

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
A = os.path.join(ROOT, 'src/main/resources/assets/papon')
W, H = 1280, 720
BOTTOM = 0.885


def quad(frame, sheet, pc, q, K, high):
    u, v, w, h, _, _ = pc
    l, t, r, b = (round(q[k] * n) for k, n in (('l', w), ('t', h), ('rt', w), ('bt', h)))
    if r <= l or b <= t: return
    a = np.zeros((h, w, 4), np.float32)
    a[t:b, l:r] = sheet[v + t:v + b, u + l:u + r]
    s, ang = q['size'], math.radians(q['turn'])
    px, py = (3, 3) if q['hung'] else (w / 2, h / 2)
    cx, cy = W / 2 + (q['x'] + px) * K, H * BOTTOM - high * K + (q['y'] + py) * K
    R = (math.hypot(w, h) + 8) * s * K
    x0, x1, y0, y1 = max(0, int(cx - R)), min(W, int(cx + R)), max(0, int(cy - R)), min(H, int(cy + R))
    if x1 <= x0 or y1 <= y0: return
    Y, X = np.mgrid[y0:y1, x0:x1] + 0.5
    dx, dy = (X - cx) / (s * K), (Y - cy) / (s * K)
    c, n = math.cos(ang), math.sin(ang)
    sx, sy = np.floor(dx * c + dy * n + px).astype(int), np.floor(-dx * n + dy * c + py).astype(int)
    ok = (sx >= 0) & (sx < w) & (sy >= 0) & (sy < h)
    p = np.where(ok[..., None], a[np.clip(sy, 0, h - 1), np.clip(sx, 0, w - 1)], 0)
    al = p[..., 3:] / 255 * q['alpha']
    col = p[..., :3] * [q['r'], q['g'], q['b']]
    f = frame[y0:y1, x0:x1]
    if q['glow']: f += col * al * ((Y > H * 0.11) & (Y < H * 0.89))[..., None]     # (the bars stay black)
    else:
        f[:] = f * (1 - al) + col * al
        if q['hot'] > 0: f += p[..., :3] * al * q['hot']
    np.clip(f, 0, 255, out=f)


def one(n, ticks, sh, out):
    sheet = np.asarray(Image.open(os.path.join(A, 'textures/gui/title_%s.png' % n)).convert('RGBA'), np.float32)
    bg = sorted(glob.glob(os.path.join(ROOT, 'build/fight/cards_bg/%s_*.png' % n)))
    v = subprocess.Popen(['ffmpeg', '-v', 'error', '-y', '-f', 'rawvideo', '-pix_fmt', 'rgb24', '-s', '%dx%d' % (W, H), '-r', '20', '-i', '-', '-pix_fmt', 'yuv420p', '-crf', '17', os.path.join(out, 'card_%s.mp4' % n)], stdin=subprocess.PIPE)
    pick, row = [round(k) for k in np.linspace(3, len(ticks) - 4, 10)], []
    for i, qs in enumerate(ticks):
        f = np.asarray(Image.open(bg[min(i, len(bg) - 1)]).convert('RGB').resize((W, H)), np.float32).copy() if bg else np.full((H, W, 3), 60, np.float32)
        k = qs['scale']
        y0, y1 = int(H * BOTTOM - (qs['height'] + 20) * k), int(H * 0.896)
        f[y0:y1] *= 1 - qs['shade'] * np.clip(np.arange(y1 - y0) / (55.0 * k), 0, 1)[:, None, None]
        for q in qs['pieces']: quad(f, sheet, sh['pieces'][q['piece']], q, k, qs['height'])
        im = f.astype(np.uint8)
        v.stdin.write(im.tobytes())
        if i in pick: row.append(im)
    v.stdin.close()
    v.wait()
    g = Image.new('RGB', (5 * 480, 2 * 270))
    for i, im in enumerate(row): g.paste(Image.fromarray(im).resize((480, 270), Image.LANCZOS), (i % 5 * 480, i // 5 * 270))
    g.save(os.path.join(out, 'card_%s.jpg' % n), quality=90)


def main():
    out = sys.argv[1] if len(sys.argv) > 1 else os.path.join(ROOT, 'build/fight')
    cards, sheets = json.load(open(os.path.join(ROOT, 'build/fight/cards.json'))), json.load(open(os.path.join(A, 'titles.json')))
    with Pool(4) as p: p.starmap(one, [(n, ticks, sheets[n], out) for n, ticks in cards.items()])


if __name__ == '__main__': main()
