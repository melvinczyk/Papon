#!/usr/bin/env python3
"""Big stills of the last simulation in one picture, build/finale/peek.png: a row for each camera (the take's own when none is given), a column for each tick.
  python3.11 tools/finale_peek.py 11822,11860 ["EYE>TARGET@FOV" ...]        W=640 the width of one still"""
import os, subprocess, sys
from PIL import Image
os.chdir(os.path.join(os.path.dirname(os.path.abspath(__file__)), '..'))
w = int(os.environ.get('W', 640)); h = w * 9 // 16
ts, cams = sys.argv[1].split(','), sys.argv[2:] or [None]
S = Image.new('RGB', (w * len(ts), h * len(cams)))
for r, c in enumerate(cams):
    p = subprocess.run([sys.executable, 'tools/finale_animatic.py', '--size', '%dx%d' % (w, h), '--no-aa', '--frame', ','.join(ts)] + (['--cam', c] if c else []), capture_output=True, text=True)
    if p.returncode: sys.exit(p.stdout + p.stderr)
    for i, t in enumerate(ts):
        f = next(x for x in ('build/finale/frame_%s.png' % t, 'build/finale/frame_%d.png' % float(t)) if os.path.exists(x))
        S.paste(Image.open(f).convert('RGB').resize((w, h)), (w * i, h * r)); os.remove(f)
S.save('build/finale/peek.png')
