#!/usr/bin/env python3
"""Whose mouth moves on every line the band has, and do their eyes ever move? From the game's own poses (tools/fight_draw.sh --pose "wake:@0-99999" first).
python3.11 tools/band_lips.py wake god guardian ..."""
import json
import os
import sys

import numpy as np

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import fight_sound as FS
import finale_animatic as F

D = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'build/fight/draw')
ROLES = 'singer trumpet_1 trumpet_2 trumpet_3 violin_1 violin_2 violin_3 guitar vihuela guitarron coro_1 coro_2 coro_3'.split()
bad = 0
for scene in sys.argv[1:]:
    P, d = F.Poses(D, scene), json.load(open('%s/%s.json' % (D, scene)))
    names, band = P.rigs['mariachi'], {i: a[0] for i, a in enumerate(P.actors) if a[1] == 'mariachi'}
    lip, eye = names.index('lip_low'), names.index('eye_r')
    ticks, rows = sorted(P.frames), {}
    for t in ticks:
        off, n = P.frames[t]
        for _ in range(n):
            k = int(P.bin[off]) | int(P.bin[off + 1]) << 8
            m = len(P.rigs[P.actors[k][1]])
            if k in band:
                a = np.frombuffer(P.bin[off + 4:off + 4 + m * 18].tobytes(), '<f2').astype(float).reshape(m, 9)
                rows.setdefault(k, {})[t / 2] = (-a[lip, 4], a[eye, 3], a[eye, 4])
            off += 4 + m * 19
    first, last = ticks[0] / 2, ticks[-1] / 2
    said = {}
    for c in d['cues']:
        if ':voice.band.' in c['sound'] and '.sigh' not in c['sound'] and first <= c['at'] <= last:
            said.setdefault((c['sound'].split('band.')[1], c['at']), len(FS.F.pcm(FS.file_of(c['sound']), 1)) / FS.SR * 20)
    for (line, at), n in sorted(said.items(), key=lambda x: x[0][1]):
        open_ = {}
        for k, who in band.items():
            v = [rows[k][t][0] for t in rows[k] if at <= t <= at + n]
            if v and max(v) - min(v) > .4:
                open_[who] = '%s %.1f px, %d%%' % (ROLES[int(who.split()[-1])], max(v) - min(v), 100 * np.mean(np.array(v) > .3))
        bad += not open_
        print('%-9s %6.0f %-14s %3.0f ticks  %s' % (scene, at, line, n, '; '.join(list(open_.values())[:4]) + (' and %d more' % (len(open_) - 4) if len(open_) > 4 else '') or 'NOBODY\'S MOUTH'))
    still = []
    for k, who in band.items():
        v = np.array([r[1:] for r in rows[k].values()])
        moves = (np.abs(np.diff(v, axis=0)).max(1) > .05).sum() if len(v) > 1 else 0
        if moves < 4:
            still.append(ROLES[int(who.split()[-1])])
    bad += len(still) > (scene not in ('tale', 'guardian', 'death'))    # (till the scar the singer's are behind his glasses)
    print('%-9s eyes: %s' % (scene, 'everybody\'s move' if not still else 'STILL: ' + ', '.join(still)))
sys.exit(bad > 0)
