#!/usr/bin/env python3
"""Every take of the last quick render on contact sheets: python3.11 tools/finale_sheet.py [per take=2] [takes a,b,...] -> build/finale/sheets/N.png
(build/finale/quick.mp4 must be of act4, or of the stretch given by the takes)."""
import json, os, subprocess, sys
from concurrent.futures import ThreadPoolExecutor
from PIL import Image, ImageDraw
os.chdir(os.path.join(os.path.dirname(os.path.abspath(__file__)), '..'))
T = json.load(open('build/finale/act1_timeline.json'))
n = int(sys.argv[1]) if len(sys.argv) > 1 else 2
only = sys.argv[2].split(',') if len(sys.argv) > 2 else None
start = float(os.environ.get('START') or T['cues']['room'])        # where the video starts (START=0 for one of the whole film)
takes = [k for k in T['takes'] if k['to'] > start and k['from'] < T['end']]
if only: takes = [k for k in takes if k['name'] in only]
cells = [(k['name'], k['from'] + (k['to'] - k['from']) * (i + .5) / n) for k in takes for i in range(n)]
V, COLS, ROWS = os.environ.get('VIDEO', 'build/finale/quick.mp4'), 4, 6
def grab(c):
    raw = subprocess.run(['ffmpeg', '-v', 'error', '-ss', '%.3f' % max(0, (c[1] - start) / 20), '-i', V, '-frames:v', '1', '-vf', 'scale=480:270', '-f', 'rawvideo', '-pix_fmt', 'rgb24', '-'], capture_output=True).stdout
    im = Image.frombytes('RGB', (480, 270), raw) if len(raw) == 480 * 270 * 3 else Image.new('RGB', (480, 270), 'red')
    d = ImageDraw.Draw(im); d.rectangle((0, 0, 170, 13), fill='black'); d.text((3, 1), '%s %d' % (c[0], c[1]), fill='yellow')
    return im
with ThreadPoolExecutor(6) as ex: ims = list(ex.map(grab, cells))
os.makedirs('build/finale/sheets', exist_ok=True)
for f in os.listdir('build/finale/sheets'): os.remove('build/finale/sheets/' + f)
for s in range(0, len(ims), COLS * ROWS):
    part = ims[s:s + COLS * ROWS]
    sh = Image.new('RGB', (480 * COLS, 270 * ((len(part) + COLS - 1) // COLS)))
    for i, im in enumerate(part): sh.paste(im, (480 * (i % COLS), 270 * (i // COLS)))
    sh.save('build/finale/sheets/%d.png' % (s // (COLS * ROWS)))
print(len(cells), 'frames,', (len(ims) + COLS * ROWS - 1) // (COLS * ROWS), 'sheets')
