#!/usr/bin/env python3.11
"""What he hums over the coupon at his window (BossState.TRUCK): La Cucaracha (traditional), mouth shut, pleased with himself. It stops for his line,
goes on, and breaks off in the middle of a note as it dawns on him. Cut to the beats of voice/boss2.json: run after gen_boss_voice.py when they move.

    python3.11 tools/gen_truck_hum.py       sounds/boss/truck_hum.ogg, its event in sounds.json"""
import json
import os

import numpy as np

import geo_util
import sfx

ASSETS = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'src', 'main', 'resources', 'assets', 'papon')
BEAT = 0.3                                                      # seconds a beat
C3 = 130.8
# (semitones over C, beats): "la cucaracha, la cucaracha, ya no puede caminar"
SONG = [(-5, .5), (-5, .5), (-5, .5), (0, 1.5), (4, 1), (-5, .5), (-5, .5), (-5, .5), (0, 1.5), (4, 1.5),
        (0, 1), (0, .5), (-1, .5), (-1, .5), (-3, .5), (-3, .5), (-5, 2)]


def hum(sec, start=0):
    """{@code sec} seconds of the tune from its {@code start}th note, sung through a shut mouth; cut dead at the end."""
    f, a = [], []
    i = start
    while sum(map(len, f)) < sec * sfx.SR:
        semi, beats = SONG[i % len(SONG)]
        n = int(beats * BEAT * sfx.SR)
        t = np.arange(n) / sfx.SR
        f.append(C3 * 2 ** (semi / 12) * (1 - 0.06 * np.exp(-t / 0.035)))              # scooped up into every note
        a.append(np.minimum(1, t / 0.03) * np.minimum(1, (n / sfx.SR - t) / 0.05) * (0.75 + 0.25 * np.exp(-t / 0.2)))
        i += 1
    n = int(sec * sfx.SR)
    f, a = np.concatenate(f)[:n], np.concatenate(a)[:n]
    r, t = sfx.rng_of(5), np.arange(n) / sfx.SR
    f = f * (1 + 0.007 * np.sin(sfx.TAU * 5.1 * t) + sfx.lp(r.normal(0, 1, n), 2) * 0.01)
    ph = np.cumsum(sfx.TAU * f / sfx.SR)
    y = sum(np.sin(k * ph + k * .6) * g for k, g in ((1, 1), (2, .75), (3, .32), (4, .16), (5, .1), (6, .06), (8, .03)))
    y = sfx.lp(y, 900) + 0.25 * sfx.bp(y, 900, 1400) + 0.03 * sfx.lp(r.normal(0, 1, n), 700)       # the nose, and some air
    y *= a
    y[-int(.012 * sfx.SR):] *= np.linspace(1, 0, int(.012 * sfx.SR))
    return y


def main():
    b = json.load(open(os.path.join(ASSETS, 'voice', 'boss2.json'), encoding='utf-8'))
    length = b['lines']['truck_look']['len']
    look, stop = b['beats']['truck.look'] / 20, b['beats']['truck.stop'] / 20
    again = look + length + 0.2
    out = np.zeros(int(stop * sfx.SR) + sfx.SR // 10)
    for at, sec, note in ((0.1, look - 0.35, 0), (again, stop - again, 10)):
        y = hum(sec, note)
        i = int(at * sfx.SR)
        out[i:i + len(y)] += y[:len(out) - i]
    sfx.write_ogg(os.path.join(ASSETS, 'sounds', 'boss', 'truck_hum.ogg'), out, peak=0.7)
    s = geo_util.read_sounds()
    s['boss.truck_hum'] = {'sounds': [{'name': 'papon:boss/truck_hum'}], 'subtitle': 'subtitles.papon.boss.truck_hum'}
    geo_util.write_sounds(s)
    print('truck_hum.ogg %.2f s, breaks off at %.2f' % (len(out) / sfx.SR, stop))


if __name__ == '__main__':
    main()
