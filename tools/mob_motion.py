#!/usr/bin/env python3
"""Which of the finale's recorded mobs stand still (docs/FINALE_HANDOFF.md §0, note 3): for every clip in run/mobcapture, how far the body's
corners travel over it, in % of the mob's height (90th percentile). Under 4 or so reads as a statue. About a second.

  python3.11 tools/mob_motion.py [part of an id ...]
"""
import json
import os
import sys

import numpy as np

RUN = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'run', 'mobcapture')


def clips(d):
    m = json.load(open(os.path.join(d, 'mesh.json')))
    raw, at = np.fromfile(os.path.join(d, 'frames.bin'), '<f4').reshape(-1, 9)[:, :3], 0
    for name, frames in m['clips'].items():
        body = []
        for layers in frames:
            big = raw[:0]
            for q in layers:
                v = raw[at:at + q['verts']]
                at += q['verts']
                if not q['texture'].endswith('misc_shadow.png') and len(v) > len(big):      # its biggest layer: the body
                    big = v
            body.append(big)
        n = min(map(len, body)) if body else 0
        if n:
            yield name, float(np.percentile(np.ptp(np.stack([b[:n] for b in body]), axis=0).max(1), 90) / max(np.ptp(body[0][:, 1]), 1e-6) * 100)


for d in sorted(os.listdir(RUN)):
    if os.path.exists(os.path.join(RUN, d, 'mesh.json')) and (len(sys.argv) < 2 or any(w in d for w in sys.argv[1:])):
        print('%-52s %s' % (d.replace('__', ':'), '  '.join('%s %.0f' % c for c in clips(os.path.join(RUN, d)))))
