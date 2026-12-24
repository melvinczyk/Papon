"""Scene 4's own sounds (boss/GodCues): a stadium shut up, the lights thrown, wind and a tumbleweed, three tuned notes and the gold on them, wings out of a back, two
fingers in a mouth, an old van and what a fist does to it, a car unfolding. python3.11 tools/gen_god_sounds.py"""
import os

import numpy as np

from geo_util import ASSETS, read_sounds, write_sounds
from sfx import SR, TAU, bell, bp, braam, choir, crackle, drum, hp, lp, mix, pad, reverb, rng_of, saw, soft, sweep_bp, sweep_lp, tt, write_ogg


def noise(sec, seed):
    return rng_of(seed).normal(0, 1, len(tt(sec)))


def hit(sec, decay, seed, lo, hi):
    t = tt(sec)
    return bp(noise(sec, seed), lo, hi) * np.exp(-t * decay)


def at(x, sec, gain=1.0):
    return np.concatenate([np.zeros(int(SR * sec)), x]) * gain


def metal(sec, modes, seed, decay=9.0):
    """Sheet metal: many close modes that beat, dying at their own speeds."""
    t, r = tt(sec), rng_of(seed)
    return sum(a * np.sin(TAU * f * (1 + r.uniform(-.004, .004)) * t + r.uniform(0, 6)) * np.exp(-t * decay * (f / 400) ** .5) for f, a in modes)


def string(f, sec, seed, bright=.5, slide=0.0):
    """A plucked nylon string (Karplus-Strong) coming up to pitch from a little under it."""
    n = int(SR * sec)
    r = rng_of(seed)
    out, p = np.zeros(n), SR / f
    buf = lp(r.uniform(-1, 1, int(p * 1.5) + 4), 5200)
    t = tt(sec)[:n]
    pitch = f * (1 - slide * np.exp(-t * 7))
    phase = np.cumsum(pitch) / SR
    # one period of a plucked string that loses its top as it rings
    y = np.zeros(n)
    for h in range(1, 26):
        if f * h > 12000:
            break
        y += np.sin(TAU * h * phase + h * .7) * abs(np.sin(np.pi * h * .19)) / h ** (1.15 - .3 * bright) * np.exp(-t * (1.1 + .55 * h))
    pluck = bp(noise(.05, seed + 1), 900, 4200) * np.exp(-tt(.05) * 90) * .5
    body = lp(noise(.12, seed + 2), 240) * np.exp(-tt(.12) * 40) * .6
    return mix(y, pluck, body)


def hush():
    """The whole stadium cut off: the last of it going round the walls, and the air left."""
    t = tt(2.2)
    roar = bp(noise(2.2, 1), 300, 1500) * np.exp(-t * 7) + .5 * lp(noise(2.2, 2), 260) * np.exp(-t * 3.2)
    return mix(reverb(roar[:int(SR * .5)] * .8, sec=2.6, wet=.8, pre=.04, dark=1800, seed=3), .9 * drum(44, .9, .4, 4))


def step():
    return reverb(mix(drum(48, .55, .8, 5), hit(.3, 26, 6, 200, 1500) * .7, hit(.4, 12, 7, 1800, 6000) * .12), sec=1.4, wet=.25, pre=.03, dark=1800, seed=5)


def out():
    """A bank of lights thrown: the relay, the hum going down, the dark it leaves."""
    t = tt(1.3)
    f = 118 * np.exp(-t * 1.5)
    hum = (np.sin(TAU * np.cumsum(f) / SR) + .5 * np.sin(TAU * np.cumsum(f * 2.01) / SR)) * np.exp(-t * 3.4) * .5
    return reverb(mix(hit(.12, 60, 8, 700, 5000) * 1.1, at(hit(.1, 70, 9, 300, 1800), .03, .9), hum, .8 * drum(52, .7, .9, 10)), sec=2.2, wet=.35, pre=.05, dark=2200, seed=8)


def clunk():
    """The one that comes on: iron, and a filament that sings."""
    t = tt(2.4)
    sing = np.sin(TAU * 1975 * t) * .035 * np.exp(-t * 1.1) + np.sin(TAU * 100 * t) * .1 * np.minimum(1, t * 4) * np.exp(-t * .9)
    return reverb(mix(metal(.9, ((183, .9), (241, .7), (402, .5), (667, .35), (1130, .2)), 11, 7), hit(.2, 40, 12, 400, 3500), 1.1 * drum(41, 1.1, 1.0, 13), sing), sec=2.8, wet=.4, pre=.05, dark=2600, seed=11)


def wind():
    n = 9.4
    t = tt(n)
    c = 420 + 170 * np.sin(TAU * .13 * t) + 90 * np.sin(TAU * .31 * t + 1)
    y = sweep_bp(noise(n, 14), c, .7) + .5 * sweep_bp(noise(n, 15), c * 2.7, .3) * (.5 + .5 * np.sin(TAU * .21 * t + 2)) + .6 * lp(noise(n, 16), 140)
    return y * np.clip(t / 1.2, 0, 1) * np.clip((n - t) / 2.6, 0, 1)


def weed():
    """Dry stalks touching down."""
    y = np.zeros(int(SR * .5))
    r = rng_of(17)
    for i in range(26):
        s = hit(.03, 160, 20 + i, 1400 + 200 * (i % 7), 7000) * r.uniform(.3, 1)
        a = int(SR * min(.45, r.exponential(.09)))
        y[a:a + len(s)] += s[:max(0, len(y) - a)]
    return mix(y, .4 * hit(.2, 30, 18, 150, 700))


def note(i):
    """He tunes: E, A, and the high E he stays on; each comes up to its pitch, and the bowl rings with it."""
    f = (82.41, 110.0, 329.63)[i - 1]
    y = mix(string(f, 3.2, 30 + i, .55, .035), .35 * string(f * 2, 2.6, 40 + i, .7, .02), .16 * bell(f * 4, 2.4, 50 + i, .4))
    return reverb(y, sec=3.4, wet=.35, pre=.03, dark=4200, seed=30 + i)


def gold():
    """Light running over him: a breath of small bells, upward."""
    t = tt(1.8)
    y = mix(*(at(bell(f, 1.2, 60 + k, .8), .045 * k, .5 - .03 * k) for k, f in enumerate((880, 1108.7, 1318.5, 1760, 2217.5, 2637))))
    air = hp(noise(1.8, 66), 5200) * np.clip(t / .5, 0, 1) * np.exp(-t * 2.2) * .12
    return reverb(mix(y, air), sec=2.4, wet=.4, pre=.02, dark=7000, seed=60)


def eyes():
    """They open."""
    t = tt(2.4)
    low = lp(saw(np.cumsum(np.full(len(t), 55.0)) / SR), 380) * np.clip(t / .06, 0, 1) * np.exp(-t * 1.5)
    return reverb(mix(low, choir([220, 277.2, 329.6], 2.2, 'ah', 3, .25, 70) * .5, bell(1318.5, 2.0, 71, .7) * .35, drum(50, 1.0, .8, 72)), sec=3.0, wet=.4, pre=.03, dark=3600, seed=70)


def burst():
    """The last chord: his back opens. Everything at once, and then the fire of it."""
    t = tt(3.6)
    rip = sweep_bp(noise(.5, 80), np.linspace(500, 4200, len(tt(.5))), 1.1) * np.clip(tt(.5) / .03, 0, 1) * np.exp(-tt(.5) * 5) * 1.3
    fire = (lp(noise(3.6, 81), 900) * .9 + bp(noise(3.6, 82), 900, 3800) * .35) * np.clip(t / .03, 0, 1) * np.exp(-t * 1.25)
    return reverb(mix(rip, fire, crackle(len(t), 34, .5, 83) * np.exp(-t * .9), 1.3 * drum(36, 1.8, 1.0, 84), .7 * braam((55, 82.4, 110, 164.8), 2.6, seed=85), at(hit(.8, 6, 86, 120, 900), .16, .9)), sec=3.4, wet=.35, pre=.04, dark=3400, seed=80)


def wing():
    """One beat of something the size of a sail."""
    t = tt(.95)
    y = sweep_bp(noise(.95, 90), 900 - 700 * np.clip(t / .5, 0, 1), .9) * np.sin(np.pi * np.clip(t / .62, 0, 1)) ** 1.6
    return reverb(mix(1.2 * y, at(drum(46, .7, .6, 91), .24, .9), at(hit(.35, 16, 92, 1500, 6000), .2, .18)), sec=1.6, wet=.25, pre=.03, dark=2600, seed=90)


def whistle():
    """Two fingers: up, and over, and down; the bowl whistles back."""
    t = tt(.62)
    f = np.interp(t, (0, .07, .2, .3, .42, .56, .62), (1500, 2250, 2420, 1980, 2900, 2050, 1700))
    env = np.interp(t, (0, .02, .27, .3, .33, .52, .62), (0, 1, .95, .35, 1, .8, 0))
    y = np.sin(TAU * np.cumsum(f) / SR) + .12 * np.sin(TAU * 2 * np.cumsum(f) / SR) + bp(noise(.62, 95), 1500, 5000) * .1
    return reverb(y * env, sec=2.2, wet=.35, pre=.12, dark=5200, seed=95)


def sputter():
    """Three cylinders out of six, all the way across the sand, nearly dying twice."""
    n = 4.0
    t = tt(n)
    u = np.clip(t / 3.7, 0, 1)
    rate = (13 + 9 * (1 - u) + 5 * np.sin(u * 25)) * np.where((u > .42) & (u < .5), .45, 1) * np.where(u > .93, .5, 1)
    ph = np.cumsum(rate) / SR
    fire = np.floor(ph)
    gain = np.where(np.isin(fire.astype(int) % 6, (1, 4)), .15, 1.0) * (.75 + .25 * np.sin(fire * 12.9898))
    pulse = np.exp(-(ph % 1) * 7)
    y = (lp(saw(np.cumsum(np.full(len(t), 46.0)) / SR) + noise(n, 96) * .8, 320) * 1.6 + bp(noise(n, 97), 400, 1800) * .28) * pulse * gain
    tin = bp(noise(n, 98), 1800, 4200) * (np.sin(TAU * 23 * t) > .72) * .1
    return mix((y + tin) * np.clip(t / .5, .15, 1) * np.clip((n - t) / .35, 0, 1))


def creak():
    t = tt(.7)
    f = 310 + 90 * np.sin(TAU * 2.1 * t) + 40 * t
    y = saw(np.cumsum(f) / SR) * (np.sin(TAU * np.cumsum(20 + 26 * t) / SR) > .1)
    return bp(y, 350, 2600) * np.sin(np.pi * np.clip(t / .7, 0, 1)) * .7


def bumper():
    """Plastic and a steel bar on sand, one end and then the other, and it lies down."""
    def clack(s, g):
        return mix(metal(.35, ((311, .7), (522, .6), (861, .4), (1390, .3)), s, 16) * .7, hit(.2, 34, s + 1, 300, 2600), hit(.15, 40, s + 2, 100, 400)) * g
    return reverb(mix(clack(101, 1), at(clack(105, 1), .29, .8), at(clack(109, 1), .52, .45), at(clack(113, 1), .66, .25)), sec=1.4, wet=.2, pre=.03, dark=3400, seed=100)


def pat():
    return reverb(mix(metal(.6, ((96, 1), (147, .8), (223, .5), (318, .25)), 120, 11), hit(.12, 50, 121, 250, 1400)), sec=1.1, wet=.15, pre=.02, dark=2200, seed=120)


def lift():
    """A ton and a half leaving the ground, complaining."""
    t = tt(1.5)
    f = np.interp(t, (0, .5, 1.1, 1.5), (92, 128, 160, 118))
    groan = bp(saw(np.cumsum(f) / SR) + .5 * saw(np.cumsum(f * 1.507) / SR), 180, 1700) * (.6 + .4 * np.sin(TAU * 11 * t)) * np.sin(np.pi * np.clip(t / 1.5, 0, 1)) ** .7
    return reverb(mix(groan * .8, at(metal(.8, ((183, .5), (277, .5), (430, .4)), 125, 8), .1), .8 * drum(43, 1.0, .5, 126), crackle(len(t), 18, .4, 127)), sec=1.8, wet=.25, pre=.03, dark=2600, seed=125)


def fold():
    """One drum, and it is smaller."""
    crunch = mix(*(at(hit(.12, 34, 130 + k, 500 + 260 * k, 3000 + 500 * k), .014 * k * (1 + .3 * k), .8 ** k) for k in range(1, 6)))
    return reverb(soft(mix(1.5 * drum(58, 1.1, 1.0, 129), crunch, metal(.7, ((141, .8), (214, .7), (377, .6), (590, .4), (905, .25)), 136, 13) * .8), 1.6), sec=2.0, wet=.28, pre=.04, dark=3000, seed=129)


def ball():
    """It lands in his palm: small, dense, one note."""
    return reverb(mix(metal(.8, ((612, .7), (917, .5), (1433, .3)), 140, 10), hit(.08, 60, 141, 400, 2500), drum(90, .3, .5, 142) * .5), sec=1.5, wet=.25, pre=.03, dark=5200, seed=140)


def unfold():
    """The bowl slows down; then panel by panel, long and wide and high, and an engine somewhere in it catching."""
    n = 2.9
    t = tt(n)
    down = np.sin(TAU * np.cumsum(np.interp(t, (0, .35, n), (320, 60, 44))) / SR) * np.exp(-t * .5) * .8
    air = sweep_bp(noise(n, 150), np.interp(t, (0, .4, 2.2, n), (2600, 300, 1500, 600)), .8) * np.interp(t, (0, .1, .6, 2.2, n), (0, .8, .35, .9, 0))
    y = mix(down, air)
    for k, s in enumerate((.35, .62, .86, 1.12, 1.3, 1.52, 1.72, 1.92, 2.1)):
        y = mix(y, at(metal(.5, ((230 + 37 * k, .6), (411 + 53 * k, .5), (760 + 71 * k, .3)), 151 + k, 12), s, .5), at(hit(.09, 60, 161 + k, 700, 5000), s, .45))
    return reverb(mix(y, at(choir([110, 164.8, 220], 1.6, 'oo', 3, .8, 170) * .4, .9)), sec=2.6, wet=.35, pre=.04, dark=4200, seed=150)


def slam():
    return reverb(soft(mix(1.5 * drum(40, 1.3, 1.0, 175), metal(.6, ((120, .8), (187, .7), (333, .5)), 176, 12), hit(.7, 7, 177, 200, 2200), at(hit(.4, 14, 178, 1500, 6000), .03, .4)), 1.5), sec=2.0, wet=.25, pre=.03, dark=2800, seed=175)


def wipe():
    """A thumb on clean paint."""
    t = tt(.24)
    f = np.interp(t, (0, .1, .24), (1250, 1720, 1480))
    return (np.sin(TAU * np.cumsum(f) / SR) + .4 * saw(np.cumsum(f) / SR)) * np.sin(np.pi * t / .24) ** .6 * (.7 + .3 * np.sin(TAU * 70 * t)) * .7


def gust():
    """What his wings do to thirteen hats."""
    t = tt(1.6)
    y = sweep_bp(noise(1.6, 180), np.interp(t, (0, .12, 1.6), (500, 1700, 280)), 1.0) * np.interp(t, (0, .08, .5, 1.6), (0, 1, .5, 0))
    flap = bp(noise(1.6, 181), 600, 2500) * (np.sin(TAU * np.cumsum(np.interp(t, (0, 1.6), (26, 9))) / SR) > .3) * np.exp(-t * 2.4) * .4
    return mix(y * 1.2, flap)


MADE = {'hush': hush, 'step': step, 'out': out, 'clunk': clunk, 'wind': wind, 'weed': weed, 'note1': lambda: note(1), 'note2': lambda: note(2), 'note3': lambda: note(3), 'gold': gold, 'eyes': eyes, 'burst': burst, 'wing': wing,
        'whistle': whistle, 'sputter': sputter, 'creak': creak, 'bumper': bumper, 'pat': pat, 'lift': lift, 'fold': fold, 'ball': ball, 'unfold': unfold, 'slam': slam, 'wipe': wipe, 'gust': gust}


def main():
    s = read_sounds()
    os.makedirs(os.path.join(ASSETS, 'sounds/god'), exist_ok=True)
    for name, make in MADE.items():
        write_ogg(os.path.join(ASSETS, 'sounds/god/%s.ogg' % name), make(), 0.9)
        s['god.' + name] = {'category': 'neutral', 'sounds': [{'name': 'papon:god/' + name, 'attenuation_distance': 64}]}
    write_sounds(s)
    print(len(MADE), 'sounds')


if __name__ == '__main__':
    main()
