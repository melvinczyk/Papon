"""Scene 5's own sounds (boss/TaleCues): the blow and the skid, a scar, the air of a stadium holding its breath; and what stands in the smoke: a fire that remembers whose it
was, stone, a sword, hooves, feathers, gates, a city's lamps going out one by one. python3.11 tools/gen_tale_sounds.py"""
import os

import numpy as np

from gen_god_sounds import at, hit, metal, noise
from geo_util import ASSETS, read_sounds, write_sounds
from sfx import SR, TAU, bell, bp, braam, choir, crackle, drum, hp, lp, mix, reverb, rng_of, saw, soft, sweep_bp, sweep_lp, tt, write_ogg


def ease(t, a, b):
    k = np.clip((t - a) / (b - a), 0, 1)
    return k * k * (3 - 2 * k)


def blow():
    """All of it in one hit, and the top taken off the world after."""
    ring = np.sin(TAU * 2950 * tt(2.4)) * np.exp(-tt(2.4) * 1.9) * .05
    return reverb(soft(mix(1.6 * drum(38, 1.5, 1.0, 1), hit(.35, 18, 2, 150, 2600) * 1.3, metal(.6, ((97, .8), (161, .6), (290, .4)), 3, 9), ring), 1.7), sec=2.8, wet=.35, pre=.04, dark=2400, seed=1)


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


def smoke():
    """A bank of it getting up: no edges, only weight."""
    n = 4.6
    t = tt(n)
    y = sweep_lp(noise(n, 45), 180 + 520 * np.sin(np.pi * np.clip(t / 3.2, 0, 1)) ** 2) * 1.2 + sweep_bp(noise(n, 46), 500 + 300 * t, .6) * .3
    return reverb(y * ease(t, 0, 1.1) * (1 - ease(t, 2.0, n)), sec=2.4, wet=.4, pre=.05, dark=1500, seed=45)


def burn():
    """It catches along the scar, end to end."""
    n = 1.7
    t = tt(n)
    f = np.interp(t, (0, .5, n), (900, 5200, 3000))
    return reverb(mix(sweep_bp(noise(n, 50), f, .8) * np.interp(t, (0, .4, 1.1, n), (0, .9, .6, 0)), crackle(len(t), 46, .6, 51) * ease(t, .1, .5) * .8, np.sin(TAU * np.cumsum(np.interp(t, (0, n), (110, 220))) / SR) * ease(t, 0, 1) * (1 - ease(t, 1.2, n)) * .3),
                  sec=1.6, wet=.25, pre=.02, dark=4200, seed=50)


def fly():
    n = 1.1
    t = tt(n)
    return reverb(mix(sweep_bp(noise(n, 55), np.interp(t, (0, .5, n), (700, 2600, 500)), 1.0) * np.sin(np.pi * np.clip(t / .95, 0, 1)) ** 1.2 * 1.2, crackle(len(t), 40, .5, 56) * .5), sec=1.6, wet=.3, pre=.03, dark=3200, seed=55)


def ignis():
    """He stands up: plates, a furnace, and two horns' worth of brass."""
    plates = mix(*(at(metal(.5, ((151 + 23 * k, .7), (267 + 31 * k, .5), (490 + 40 * k, .3)), 60 + k, 11), .09 * k, .8 - .1 * k) for k in range(5)))
    t = tt(2.6)
    fire = lp(noise(2.6, 66), 700) * ease(t, 0, .3) * np.exp(-t * 1.3)
    return reverb(soft(mix(braam((49, 73.4, 98, 146.8), 2.4, seed=67), plates * .8, fire, 1.1 * drum(41, 1.3, .8, 68)), 1.4), sec=3.0, wet=.35, pre=.04, dark=2600, seed=60)


def swing():
    n = 1.0
    t = tt(n)
    return reverb(mix(sweep_bp(noise(n, 70), np.interp(t, (0, .42, .5, n), (380, 3400, 900, 300)), 1.1) * np.interp(t, (0, .1, .44, .6, n), (0, .3, 1.3, .3, 0)), lp(noise(n, 71), 300) * ease(t, .1, .45) * np.exp(-np.clip(t - .45, 0, 9) * 8)), sec=1.8, wet=.3, pre=.03, dark=3000, seed=70)


def burst():
    """It breaks on him like a wave of sparks. He did not notice."""
    t = tt(2.2)
    glass = mix(*(at(bell(1500 + 430 * k, .8, 80 + k, .8), .02 * k, .3 - .03 * k) for k in range(7)))
    return reverb(mix(hit(.3, 20, 75, 300, 4200) * 1.2, .9 * drum(55, .8, .8, 76), crackle(len(t), 60, .7, 77) * np.exp(-t * 2.2), glass, hp(noise(2.2, 78), 4200) * np.exp(-t * 3) * .3), sec=2.4, wet=.35, pre=.03, dark=5200, seed=75)


def helm():
    """An iron head on sand: once, over, and still."""
    def clank(s, g):
        return mix(metal(.7, ((187, .9), (341, .7), (566, .5), (923, .3), (1490, .15)), s, 8), hit(.25, 26, s + 1, 150, 1600), .7 * drum(62, .5, .6, s + 2)) * g
    roll = bp(noise(.6, 95), 300, 1500) * np.exp(-tt(.6) * 5) * .4
    return reverb(mix(clank(90, 1), at(clank(93, 1), .30, .45), at(roll, .34), at(clank(96, 1), .55, .2)), sec=1.8, wet=.25, pre=.03, dark=3600, seed=90)


def throne():
    """A chair nobody has ruled from: one warm chord, from far up."""
    t = tt(4.2)
    y = mix(choir([146.8, 220, 293.7, 370], 4.0, 'oo', 4, 1.0, 100) * .7, bell(587.3, 3.2, 101, .5) * .3, lp(saw(np.cumsum(np.full(len(t), 73.4)) / SR), 260) * ease(t, 0, 1.2) * (1 - ease(t, 2.4, 4.2)) * .5)
    return reverb(y, sec=3.4, wet=.5, pre=.06, dark=3000, seed=100)


def stone():
    """A hand's breadth of it at a time."""
    t = tt(.7)
    grind = bp(noise(.7, 110), 90, 900) * (.5 + .5 * (np.sin(TAU * 31 * t) > 0)) * np.interp(t, (0, .05, .25, .4), (0, 1.2, .8, 0))
    return reverb(mix(grind, .9 * drum(47, .7, .8, 111), at(hit(.2, 22, 112, 200, 2400), .24, .6)), sec=1.6, wet=.3, pre=.03, dark=2000, seed=110)


def glyph():
    """A line of it lights: a chisel, and gold."""
    return reverb(mix(hit(.05, 90, 120, 1500, 6000) * .7, metal(.3, ((880, .5), (1320, .3)), 121, 14), bell(440, 2.4, 122, .6) * .6, at(bell(659.3, 2.0, 123, .6), .05, .4)), sec=2.6, wet=.4, pre=.03, dark=5200, seed=120)


def sword():
    """A point let down on stone, and the length of it ringing."""
    t = tt(3.0)
    ring = sum(a * np.sin(TAU * f * t + p) * np.exp(-t * d) for f, a, p, d in ((1108.7, .5, 0, 1.4), (2217, .3, 1, 2.0), (3320, .18, 2, 2.9), (1662, .25, .5, 1.8)))
    scrape = sweep_bp(noise(.4, 130), np.linspace(2200, 6200, len(tt(.4))), .5) * np.sin(np.pi * tt(.4) / .4) * .5
    return reverb(mix(scrape, at(ring, .3), at(hit(.06, 80, 131, 800, 5000), .3, .8)), sec=2.8, wet=.4, pre=.03, dark=6500, seed=130)


def paper():
    """A coupon snapped open between two fingers."""
    def flick(s, g):
        t = tt(.11)
        return hp(noise(.11, s), 1400) * np.exp(-t * 38) * (.5 + .5 * np.sin(TAU * 160 * t)) * g
    return mix(flick(140, .8), at(flick(141, 1), .07), at(flick(142, .5), .16))


def hoof():
    return reverb(mix(drum(74, .3, .9, 150), hit(.09, 46, 151, 250, 2000) * .8, metal(.25, ((640, .25), (1010, .15)), 152, 18)), sec=1.3, wet=.3, pre=.03, dark=1900, seed=150)


def jade():
    """What his friend saw: feathers opening, more and more of them, and a rattle as long as a street."""
    n = 5.0
    t = tt(n)
    fan = np.zeros(len(t))
    for k in range(17):
        s = bp(noise(.16, 160 + k), 1200 + 160 * k, 5200) * np.exp(-tt(.16) * 26)
        a = int(SR * .045 * k)
        fan[a:a + len(s)] += s * .7
    rattle = hp(noise(n, 180), 3600) * (np.sin(TAU * np.cumsum(np.interp(t, (0, .8, 2.4, n), (14, 24, 31, 18))) / SR) > .2) * ease(t, .8, 1.8) * (1 - ease(t, 2.8, n)) * .3
    y = mix(fan, rattle, choir([155.6, 233.1, 311.1, 392, 466.2], 4.6, 'ah', 5, .9, 181) * .8, at(mix(*(at(bell(f, 2.4, 182 + i, .6), .16 * i, .22) for i, f in enumerate((932, 1175, 1397, 1865)))), .5))
    return reverb(y, sec=3.6, wet=.5, pre=.05, dark=5200, seed=160)


def gate():
    """Two leaves eighty feet high that have never been opened to anyone."""
    n = 4.0
    t = tt(n)
    f = 62 + 22 * np.sin(TAU * .9 * t) + 30 * ease(t, .4, 1.8)
    groan = bp(saw(np.cumsum(f) / SR) + .6 * saw(np.cumsum(f * 1.41) / SR), 90, 1300) * (np.sin(TAU * np.cumsum(9 + 7 * np.sin(TAU * .7 * t)) / SR) > -.3) * ease(t, .25, .7) * (1 - ease(t, 1.7, 2.4))
    bolt = mix(metal(.7, ((118, 1), (201, .7), (333, .5), (560, .3)), 190, 8), 1.1 * drum(44, 1.0, .9, 191))
    return reverb(soft(mix(bolt, groan * .9, at(1.3 * drum(35, 1.6, 1.0, 192), 1.75), at(hit(.5, 12, 193, 100, 900), 1.75)), 1.3), sec=3.2, wet=.4, pre=.05, dark=1900, seed=190)


def out():
    """A lamp, pinched."""
    t = tt(.5)
    f = np.interp(t, (0, .12, .5), (520, 250, 190))
    return reverb(mix(np.sin(TAU * np.cumsum(f) / SR) * np.exp(-t * 11) * .5, bp(noise(.5, 200), 500, 2600) * np.exp(-t * 24) * .8), sec=1.8, wet=.4, pre=.03, dark=2400, seed=200)


def last():
    """And that was his house."""
    t = tt(3.2)
    f = np.interp(t, (0, .4, 3.2), (311, 196, 98))
    return reverb(mix(np.sin(TAU * np.cumsum(f) / SR) * np.exp(-t * 2.0) * .5, bp(noise(3.2, 205), 400, 2200) * np.exp(-t * 12), .9 * drum(36, 1.8, .7, 206)), sec=3.6, wet=.5, pre=.05, dark=1700, seed=205)


def heart():
    return reverb(mix(drum(46, .42, 1.0, 210), at(drum(41, .5, .8, 211), .24, .8)), sec=1.2, wet=.2, pre=.02, dark=700, seed=210)


def jaw():
    """A jaw going further than a jaw goes: a small dry hinge, and it stops."""
    t = tt(.5)
    creak = bp(np.sign(np.sin(TAU * np.cumsum(np.interp(t, (0, .34), (46, 21))) / SR)) * .6 + noise(.5, 230) * .3, 500, 2400) * np.interp(t, (0, .03, .3, .36), (0, 1, .8, 0))
    return reverb(mix(creak * .8, at(hit(.07, 60, 231, 200, 1400), .33, .9)), sec=.8, wet=.15, pre=.01, dark=2600, seed=230)


def slip():
    """A notch down his nose."""
    t = tt(.16)
    return bp(mix(np.sin(TAU * np.cumsum(np.interp(t, (0, .16), (1500, 940))) / SR) * .5, noise(.16, 233) * .4), 700, 4200) * np.interp(t, (0, .02, .12, .16), (0, 1, .7, 0))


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


MADE = {k: globals()[k] for k in ('blow', 'skid', 'air', 'scar', 'cough', 'ember', 'smoke', 'helm', 'throne', 'stone', 'glyph', 'sword', 'paper', 'hoof', 'jade', 'gate', 'out', 'last', 'heart', 'jaw', 'slip', 'shades', 'dread')}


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
