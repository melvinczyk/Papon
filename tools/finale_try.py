#!/usr/bin/env python3
"""Cameras tried side by side on the last simulation, in one picture (about half a second each): build/finale/try.png
  python3.11 tools/finale_try.py [-w 480] [-c 4] "TICK EYE>TARGET@FOV" ...      EYE, TARGET: x,y,z or ghost, van, skyline, rope:NAME, each with +dx,dy,dz
  "TICK" alone: the take's own camera. With "TICK r DIST ANGLE UP [AIM_UP [ASIDE]] @FOV": round his face, ANGLE degrees from straight ahead of him
  (+ to his left), UP blocks over it, aimed AIM_UP over it and ASIDE to the camera's right; "TICK v ..." the same in the van's own frame (its yaw and pitch)."""
import argparse, gc, math, multiprocessing as mp, os, sys
import numpy as np
from PIL import Image, ImageDraw
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import finale_animatic as A
ap = argparse.ArgumentParser()
ap.add_argument('-w', type=int, default=480), ap.add_argument('-c', type=int, default=4), ap.add_argument('-o', default='build/finale/try.png'), ap.add_argument('shots', nargs='+')
a = ap.parse_args()
os.chdir(os.path.join(os.path.dirname(os.path.abspath(__file__)), '..'))
W, H = a.w, a.w * 9 // 16
tl = A.load_timeline(); A.take_look(tl)
A._scene = S = A.Scene(tl, W, H, 1, False)
rate = tl.get('rate', 20)

def frame(j):
    t, _, cam = j.partition(' ')
    fr = tl['frames'][int(round(float(t) * rate / 20))]
    if not cam:
        return fr
    fr = dict(fr); fr['roll'] = 0
    if '@' in cam:
        cam, f = cam.rsplit('@', 1); fr['fov'] = float(f)
    if cam[:2] in ('r ', 'v '):
        v = [float(x) for x in cam.split()[1:]] + [0, 0]
        face, yaw, up = A.mark(fr, 'ghost'), fr['ghost' if cam[0] == 'r' else 'van']['yaw'], np.array([0, 1.0, 0])
        y = math.radians(yaw - v[1]); d = np.array([-math.sin(y), 0, math.cos(y)])
        if cam[0] == 'v':
            p, w = math.radians(fr['van'].get('pitch', 0)), math.radians(yaw)
            f = np.array([-math.sin(w), 0, math.cos(w)]); f, up = f * math.cos(p) + up * math.sin(p), up * math.cos(p) - f * math.sin(p)
            l = np.array([math.cos(w), 0, math.sin(w)]); d = f * math.cos(math.radians(v[1])) + l * math.sin(math.radians(v[1]))
        eye = face + d * v[0] + up * v[2]
        aim = face + up * v[3] + np.array([d[2], 0, -d[0]]) * v[4]
        fr['eye'], fr['aim'] = list(eye), list(aim)
    else:
        e, m = cam.split('>'); fr['eye'], fr['aim'] = list(A.mark(fr, e)), list(A.mark(fr, m))
    return fr

def draw(j):
    im = S.frame(frame(j)).convert('RGB').resize((W, H)); ImageDraw.Draw(im).text((4, H * .12), j, fill=(255, 255, 0)); return im.tobytes()

S.frame(frame(a.shots[0])); gc.freeze()
with mp.get_context('fork').Pool(4) as p: raw = p.map(draw, a.shots, chunksize=1)
out = Image.new('RGB', (W * a.c, H * -(-len(raw) // a.c)))
for i, r in enumerate(raw): out.paste(Image.frombytes('RGB', (W, H), r), (i % a.c * W, i // a.c * H))
out.save(a.o)
