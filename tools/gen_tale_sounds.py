"""Scene 5's own sounds (boss/TaleCues): the blow, a scar, the air of a stadium holding its breath, a cough, a pair of shades on the boards, a helmet in
the sand, the moon. (Nine; scenes 6 to 8 borrow some.) python3.11 tools/gen_tale_sounds.py"""
import os

import numpy as np

from gen_god_sounds import at, hit, metal, noise
from geo_util import ASSETS, read_sounds, write_sounds
from sfx import SR, TAU, bell, bp, braam, choir, crackle, drum, hp, lp, mix, reverb, rng_of, saw, soft, sweep_bp, sweep_lp, tt, write_ogg


def ease(t, a, b):
    k = np.clip((t - a) / (b - a), 0, 1)
    return k * k * (3 - 2 * k)


def skid():
    t = tt(.9)
    return bp(noise(.9, 5), 700, 5200) * np.interp(t, (0, .04, .5, .9), (0, 1, .35, 0)) * (.7 + .3 * lp(noise(.9, 6), 30) * 6) + .5 * lp(noise(.9, 7), 300) * np.exp(-t * 7)


def air():
    """Thousands of people not breathing: a low room, and one flag."""
    n = 6.5
    t = tt(n)
    room = lp(noise(n, 10), 170) * .9 + sweep_bp(noise(n, 11), 360 + 120 * np.sin(TAU * .17 * t), .5) * .45
    flag = bp(noise(n, 12), 400, 1700) * (np.sin(TAU * np.cumsum(5 + 2 * np.sin(TAU * .4 * t)) / SR) > .72) * .16
    return (room + flag) * np.clip(t / .8, 0, 1) * np.clip((n - t) / 2.2, 0, 1)


def scar():
    """It opens: wet, small, close; and a low note under it that is not his."""
    t = tt(1.8)
    wet = mix(*(at(hit(.06, 70, 20 + i, 500 + 260 * i, 2600 + 300 * i), .05 * i + .02 * (i % 3), .9 - .1 * i) for i in range(7)))
    low = lp(saw(np.cumsum(np.full(len(t), 41.2)) / SR), 220) * ease(t, .1, .7) * np.exp(-t * 1.4) * .7
    return reverb(mix(wet, low), sec=1.8, wet=.2, pre=.02, dark=2200, seed=20)


def cough():
    """Twice, from the bottom of him, and what comes up on the sand."""
    def one(s, f):
        t = tt(.34)
        body = lp(saw(np.cumsum(f * np.exp(-t * 2.2)) / SR), 900) * np.exp(-t * 11)
        return mix(bp(noise(.34, s), 300, 2100) * np.exp(-t * 15) * 1.1, body * .9)
    drops = mix(*(at(hit(.05, 90, 34 + i, 900, 4200), .52 + .07 * i, .35 - .05 * i) for i in range(5)))
    return reverb(mix(one(30, 118), at(one(31, 104), .36, 1.1), drops), sec=1.2, wet=.18, pre=.02, dark=2200, seed=30)


def ember():
    """The head has a little fire left in it."""
    n = 3.4
    t = tt(n)
    return mix(crackle(len(t), 22, .5, 40) * .8, lp(noise(n, 41), 500) * .4 * (.7 + .3 * np.sin(TAU * 7 * t))) * np.clip(t / .15, 0, 1) * np.clip((n - t) / 1.4, 0, 1)


def helm():
    """An iron head on sand: once, over, and still."""
    def clank(s, g):
        return mix(metal(.7, ((187, .9), (341, .7), (566, .5), (923, .3), (1490, .15)), s, 8), hit(.25, 26, s + 1, 150, 1600), .7 * drum(62, .5, .6, s + 2)) * g
    roll = bp(noise(.6, 95), 300, 1500) * np.exp(-tt(.6) * 5) * .4
    return reverb(mix(clank(90, 1), at(clank(93, 1), .30, .45), at(roll, .34), at(clank(96, 1), .55, .2)), sec=1.8, wet=.25, pre=.03, dark=3600, seed=90)


def heart():
    return reverb(mix(drum(46, .42, 1.0, 210), at(drum(41, .5, .8, 211), .24, .8)), sec=1.2, wet=.2, pre=.02, dark=700, seed=210)


def shades():
    """Off, and onto the boards: gold wire and two lenses, a bounce, another."""
    def tick(s, g):
        return mix(metal(.32, ((2100, .5), (3350, .35), (4720, .2)), s, 26) * g, hit(.04, 110, s + 1, 900, 5200) * g * .8, .4 * drum(150, .1, .3, s + 2) * g)
    return reverb(mix(tick(240, 1), at(tick(244, .6), .13), at(tick(248, .4), .21), at(tick(252, .22), .26)), sec=1.4, wet=.22, pre=.02, dark=5200, seed=240)


def dread():
    """Something the size of a sea turns to look."""
    n = 5.6
    t = tt(n)
    y = mix(lp(saw(np.cumsum(np.interp(t, (0, n), (36.7, 34.6))) / SR) + .7 * saw(np.cumsum(np.interp(t, (0, n), (36.9, 51.9))) / SR), 240) * 1.2, choir([110, 116.5, 164.8], n - .4, 'oo', 4, 2.0, 215) * .5)
    return reverb(y * ease(t, 0, 2.2) * (1 - ease(t, 3.4, n)), sec=3.4, wet=.5, pre=.06, dark=1300, seed=215)


MADE = {k: globals()[k] for k in ('skid', 'air', 'scar', 'cough', 'ember', 'helm', 'heart', 'shades', 'dread')}


def main():
    s = read_sounds()
    os.makedirs(os.path.join(ASSETS, 'sounds/tale'), exist_ok=True)
    for name, make in MADE.items():
        write_ogg(os.path.join(ASSETS, 'sounds/tale/%s.ogg' % name), make(), 0.9)
        s['tale.' + name] = {'category': 'neutral', 'sounds': [{'name': 'papon:tale/' + name, 'attenuation_distance': 64}]}
    write_sounds(s)
    print(len(MADE), 'sounds')


if __name__ == '__main__':
    main()
