#!/usr/bin/env python3
"""Is every one of the band at it, all the way through? From the game's own poses (tools/fight_draw.sh --list "apology:@0-99999" first): how far each player's hands
move in every half second, who stands idle and when, and when the singer's mouth is open.   python3.11 tools/fight_band.py apology"""
import json
import os
import sys

import numpy as np

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import finale_animatic as F

S = sys.argv[1] if len(sys.argv) > 1 else 'apology'
D = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'build/fight/draw')
WHO = ['singer'] + [''] * 12
P = F.Poses(D, S)
names = P.rigs['mariachi']
nb = len(names)
ticks = sorted(P.frames)
band = [i for i, (_, rig) in enumerate(P.actors) if rig == 'mariachi']
at = {i: [] for i in band}
for t in ticks:
    off, n = P.frames[t]
    for _ in range(n):
        k = int(P.bin[off]) | int(P.bin[off + 1]) << 8
        m = len(P.rigs[P.actors[k][1]])
        if k in at:
            at[k].append(np.frombuffer(P.bin[off + 4:off + 4 + m * 18].tobytes(), '<f2').astype(float).reshape(m, 9))
        off += 4 + m * 19
ix = {b: names.index(b) for b in ('arm_r', 'arm_l', 'lip_low', 'trumpet', 'violin', 'bow', 'valve_1', 'valve_2', 'valve_3') if b in names}
bad = 0
for k in band:
    a = np.array(at[k])                                                        # (tick, bone, rotation 3 + position 3 + scale 3)
    arm = np.degrees(a[:, ix['arm_r'], :3])
    press = a[:, [ix['valve_1'], ix['valve_2'], ix['valve_3']], 4]
    W = 10
    move = np.array([(arm[i:i + W].max(0) - arm[i:i + W].min(0)).max() for i in range(len(a) - W)])
    keys = np.array([(press[i:i + W].max(0) - press[i:i + W].min(0)).max() for i in range(len(a) - W)])
    # (a horn is seen to be played by its bell going up and down as much as by its valves)
    work = np.maximum(move / 6, keys / 0.3)                                    # (1: just about seen to play)
    idle = np.flatnonzero(work < 1)
    lip = -a[:, ix['lip_low'], 4]
    runs = np.split(idle, np.flatnonzero(np.diff(idle) > 1) + 1) if len(idle) else []
    bad += len(runs)
    print('%-8s arm %4.0f deg, valves %.1f px in half a second (middle), at least %.1f%s%s' % (P.actors[k][0], np.median(move), np.median(keys), work.min(),
          '   IDLE ' + ', '.join('%d-%d' % (ticks[r[0]] / 2, ticks[r[-1]] / 2) for r in runs[:6]) if runs else '', '   mouth open %d ticks, first %d, up to %.1f px' % ((lip > .4).sum(), ticks[int(np.argmax(lip > .4))] / 2, lip.max()) if (lip > .4).any() else ''))
print('band: %s' % ('everyone plays all the way' if not bad else '%d stretches of somebody idle' % bad))
sys.exit(bad > 0)
