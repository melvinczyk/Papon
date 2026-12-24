#!/usr/bin/env python3
"""A drawn clip (tools/fight_draw.sh <scene>:@0-99999) as a page of pictures, big enough to judge a move by.
    python3 tools/fight_strip.py apology 230 340 [every 6] [across 4]     -> build/fight/<scene>_strip.jpg; ticks of the clip"""
import os
import sys

import cv2
import numpy as np

OUT = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'build', 'fight')
n, a, z = sys.argv[1], int(sys.argv[2]), int(sys.argv[3])
every, across = (int(sys.argv[i]) if len(sys.argv) > i else d for i, d in ((4, 6), (5, 4)))
v = cv2.VideoCapture(os.path.join(OUT, n + '_clip.mp4'))
got = []
for t in range(a, z, every):
    v.set(cv2.CAP_PROP_POS_FRAMES, t)
    ok, im = v.read()
    if not ok:
        break
    im = im[im.shape[0] // 14:-im.shape[0] // 14 or None].copy()
    cv2.putText(im, str(t), (6, 18), cv2.FONT_HERSHEY_SIMPLEX, 0.55, (255, 255, 255), 2)
    got.append(im)
while len(got) % across:
    got.append(np.zeros_like(got[0]))
page = np.vstack([np.hstack(got[i:i + across]) for i in range(0, len(got), across)])
p = os.path.join(OUT, n + '_strip.jpg')
cv2.imwrite(p, page, [cv2.IMWRITE_JPEG_QUALITY, 88])
print(p, page.shape)
