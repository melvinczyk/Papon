"""Scene 4's own sounds (boss/GodCues): a stadium shut up, the lights thrown, wind and a tumbleweed, the gold his strings put on him, wings out of a back and a stadium
on fire (in the record's own G), a fist, two fingers in a mouth, an old van and what a hand does to it, a car the sky builds, and its whole drift, engine and rubber.
python3.11 tools/gen_god_sounds.py [--only a,b]"""
import os
import sys

import numpy as np

from geo_util import ASSETS, read_sounds, write_sounds
from sfx import SR, TAU, bell, bp, braam, choir, crackle, drum, hp, lp, fade, mix, reverb, rng_of, saw, soft, sweep_bp, sweep_lp, tt, write_ogg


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


def ember():
    """What he was wearing, going up."""
    t = tt(1.7)
    y = sweep_bp(noise(1.7, 100), np.interp(t, (0, .12, 1.7), (400, 1500, 500)), .9) * np.interp(t, (0, .06, .4, 1.7), (0, 1, .4, 0))
    return reverb(mix(y, crackle(len(t), 40, .5, 101) * np.exp(-t * 1.5), .8 * drum(60, .7, .6, 102)), sec=2.0, wet=.3, pre=.03, dark=4200, seed=100)


def ring():
    """One more ring of the sun, lit: stone, and light going round it."""
    t = tt(2.0)
    low = drum(49, 1.4, .9, 110) * 1.2
    grind = bp(noise(.5, 111), 120, 900) * np.exp(-tt(.5) * 7) * .5
    shine = sum(a * np.sin(TAU * f * t + k) * np.exp(-t * d) for k, (f, a, d) in enumerate(((392, .5, 2.2), (587.3, .4, 2.6), (784, .35, 3.0), (1174.7, .2, 3.8))))
    return reverb(mix(low, grind, .45 * shine * np.clip(t / .02, 0, 1), choir([98, 146.8, 196], 1.6, 'ah', 2, .15, 112) * .35), sec=2.8, wet=.4, pre=.03, dark=4200, seed=110)


def charge():
    """The breath before it (serenade.pick to last, 2.1 s): everything in the bowl on its way to him, higher and higher, and then it is not there."""
    n = 2.1
    t = tt(n)
    k = t / n
    air = sweep_bp(noise(n, 120), 220 * (22 ** k), .7) * k ** 1.7 * 1.5
    tone = saw(np.cumsum(TAU * 98 * 2 ** (k * 1.0)) / SR) * .35 + saw(np.cumsum(TAU * 98.9 * 2 ** (k * 1.0)) / SR) * .35
    tone = sweep_lp(tone, 200 + 3800 * k ** 2) * k ** 1.4
    beat = np.sin(TAU * np.cumsum(4 + 18 * k ** 2) / SR) * .3 + .7
    y = mix((air + tone) * beat, choir([196, 293.7, 392], n, 'ah', 3, n * .9, 121, glide=None) * .5 * k ** 2, at(np.sin(TAU * np.cumsum(30 + 30 * tt(1.6) / 1.6) / SR) * (tt(1.6) / 1.6) ** 2, .5, .9))
    return fade(y[:int(SR * (n - .05))], .05, .012)


def burst():
    """The downbeat: his back opens, and so does the stadium. In the song's own G."""
    n = 5.0
    t = tt(n)
    rip = sweep_bp(noise(.6, 80), np.linspace(500, 4600, len(tt(.6))), 1.1) * np.clip(tt(.6) / .02, 0, 1) * np.exp(-tt(.6) * 5) * 1.4
    fire = (lp(noise(n, 81), 900) * 1.0 + bp(noise(n, 82), 900, 3800) * .4) * np.clip(t / .03, 0, 1) * np.exp(-t * .8)
    boom = 1.7 * drum(34, 2.4, 1.0, 84) + .9 * drum(49, 2.4, .8, 87)
    sing = choir([196, 293.7, 392, 587.3], 3.6, 'ah', 3, .06, 88) * np.exp(-tt(3.6) * .55) * .9
    return soft(reverb(mix(rip, fire, crackle(len(t), 40, .5, 83) * np.exp(-t * .6), boom, .9 * braam((49, 73.4, 98, 146.8, 196), 4.0, (300, 3000, 700), 85), sing, at(hit(.9, 5, 86, 120, 900), .14, .9)), sec=4.0, wet=.35, pre=.04, dark=3800, seed=80), 1.4)


def column():
    """One of the fires in the sand going up: gas, then flame."""
    n = 1.7
    t = tt(n)
    y = sweep_bp(noise(n, 130), np.interp(t, (0, .1, .5, n), (300, 1900, 800, 300)), 1.0) * np.interp(t, (0, .04, .5, n), (0, 1.2, .6, 0))
    body = lp(noise(n, 131), 420) * np.interp(t, (0, .05, .6, n), (0, 1.3, .6, 0))
    flap = 1 + .35 * np.sin(TAU * np.cumsum(np.interp(t, (0, n), (17, 11))) / SR)
    return reverb(mix((y + body) * flap, .8 * drum(52, .7, .5, 132), crackle(len(t), 26, .4, 133) * np.exp(-t * 1.2)), sec=1.6, wet=.25, pre=.02, dark=3000, seed=130)


def boom():
    """One on the walls."""
    n = 2.6
    t = tt(n)
    y = mix(1.5 * drum(38, 1.8, 1.0, 140), hit(1.2, 4.2, 141, 60, 900) * 1.3, hit(.25, 20, 142, 1200, 7000) * .8, at(crackle(int(SR * 1.8), 30, .5, 143) * np.exp(-tt(1.8) * 1.6), .15))
    return soft(reverb(y, sec=3.2, wet=.4, pre=.05, dark=2600, seed=140), 1.5)


def dragons():
    """Two of them, all fire, going round him: a roar that passes, and passes again."""
    n = 3.3
    t = tt(n)
    pas = .55 + .45 * np.cos(TAU * (t * 1.15 + .06 * np.sin(t * 5))) ** 2
    fire = (lp(noise(n, 190), 700) * 1.1 + bp(noise(n, 191), 700, 2600) * .5) * pas
    f = np.interp(t, (0, .5, 1.6, n), (70, 118, 96, 60)) * (1 + .03 * np.sin(TAU * 27 * t))
    throat = sweep_lp(saw(np.cumsum(TAU * f) / SR) + .7 * saw(np.cumsum(TAU * f * 1.013) / SR + 1), 500 + 900 * pas) * (.7 + .3 * np.sin(TAU * 31 * t)) * .6
    return reverb(mix((fire + throat) * np.interp(t, (0, .35, 2.7, n), (0, 1, .9, 0)), crackle(len(t), 24, .4, 192) * .6), sec=1.8, wet=.25, pre=.03, dark=2600, seed=190)


def quench():
    """His fist shuts on all of it."""
    t = tt(.5)
    snuff = sweep_bp(noise(.5, 200), np.interp(t, (0, .14, .5), (3200, 260, 120)), 1.0) * np.exp(-t * 7) * 1.4
    return reverb(mix(snuff, 1.5 * drum(41, 1.2, 1.0, 201), hit(.12, 40, 202, 300, 2600) * .9), sec=4.2, wet=.5, pre=.05, dark=1900, seed=200)


def purple():
    """It is coming out between his fingers (1.3 s, up to the throw)."""
    n = 1.35
    t = tt(n)
    k = t / n
    hum = sum(saw(np.cumsum(TAU * 73.4 * m * (1 + .5 * k ** 2)) / SR) * a for m, a in ((1, .5), (1.007, .5), (2.01, .3), (3.02, .2)))
    hum = sweep_lp(hum, 260 + 3600 * k ** 1.6) * (.6 + .4 * np.sin(TAU * np.cumsum(9 + 26 * k) / SR))
    return mix(hum * k ** .8, crackle(len(t), 90, .9, 210) * k, sweep_bp(noise(n, 211), 600 + 3600 * k, .6) * k ** 2 * .9)


def bolt():
    """One, and close: the crack is on top of the light."""
    n = 2.2
    t = tt(n)
    crack = hp(noise(.22, 220), 900) * np.exp(-tt(.22) * 24) * 1.4
    tear = bp(noise(n, 221), 200, 3000) * np.exp(-t * 6) * (1 + .7 * lp(noise(n, 222), 40) * 6)
    roll = lp(noise(n, 223), 170) * np.interp(t, (0, .05, .4, n), (0, 1.3, .8, 0)) * (1 + .4 * np.sin(TAU * 5 * t))
    return soft(reverb(mix(crack, tear, roll, 1.4 * drum(36, 1.5, 1.0, 224), at(metal(.7, ((211, .7), (367, .6), (691, .4), (1240, .3)), 225, 10), .03, .7)), sec=2.6, wet=.3, pre=.03, dark=3600, seed=220), 1.5)


def opened():
    """And it is a car."""
    return soft(reverb(mix(1.6 * drum(36, 2.0, 1.0, 230), braam((49, 73.4, 98, 146.8), 2.6, (300, 3200, 600), 231), choir([196, 233.1, 293.7, 392], 2.2, 'ah', 3, .08, 232) * np.exp(-tt(2.2) * .8) * .8, metal(1.0, ((180, .7), (290, .6), (523, .4)), 233, 8) * .7, hit(1.0, 4, 234, 200, 3000)), sec=3.4, wet=.4, pre=.04, dark=4000, seed=230), 1.4)


def fall():
    """Something very heavy, on its way down (0.55 s)."""
    n = .6
    t = tt(n)
    return mix(sweep_bp(noise(n, 240), np.interp(t, (0, n), (2600, 500)), .9) * (t / n) ** 1.2 * 1.3, np.sin(TAU * np.cumsum(np.interp(t, (0, n), (420, 90))) / SR) * (t / n) * .6)


def slam():
    """And there it is."""
    n = 3.0
    t = tt(n)
    y = mix(1.9 * drum(33, 2.2, 1.0, 175), 1.0 * drum(52, 1.2, 1.0, 179), metal(.9, ((120, .8), (187, .7), (333, .5), (610, .3)), 176, 10), hit(1.2, 4, 177, 80, 1800) * 1.4, at(hit(.5, 12, 178, 1500, 7000), .02, .6), lp(noise(n, 174), 300) * np.exp(-t * 1.5) * .8)
    return soft(reverb(y, sec=3.2, wet=.35, pre=.04, dark=3000, seed=175), 1.6)


def beat_of(key, default):
    import json
    with open(os.path.join(ASSETS, 'voice/boss2.json')) as f:
        return json.load(f)['beats'].get(key, default) / 20


def drift():
    """The whole of it, from its tyres lighting (showcar.burn) to its mark (showcar.stop) and a breath after: the engine on its limiter, dropping onto the clutch as it
    leaves, held on the throttle all the way round, up again for the spins; the rubber the whole way; a lift at the end, the valve, and what is left in the pipe."""
    import gen_skyline_sounds as G
    burn, go, spin, stop = (beat_of('showcar.' + k, d) for k, d in (('burn', 12), ('launch', 30), ('spin', 116), ('stop', 144)))
    go, spin, stop = go - burn, spin - burn, stop - burn
    n = stop + 1.6
    t = tt(n)

    def rpm(x):
        base = np.interp(x, (0, .25, go - .1, go + .12, go + .9, go + 2.2, spin - .4, spin, spin + .5, stop - .15, stop + .5, n), (1100, 6900, 7500, 5200, 6300, 7000, 6200, 5600, 7500, 7300, 2200, 1050))
        limit = np.where(((x > .3) & (x < go - .05)) | ((x > spin + .45) & (x < stop - .1)), 330 * np.sign(np.sin(TAU * 13 * x)), 0)
        feather = 260 * np.sin(TAU * 1.7 * x) * ((x > go + .5) & (x < spin))
        return base + limit + feather

    def load(x):
        return np.interp(x, (0, .1, stop - .1, stop, n), (.6, 1, 1, .08, .15))

    eng = G.sweep(rpm, load, n, seed=77, burble=.6)
    m = len(eng)
    eng = eng / (np.std(eng[int(SR * go):int(SR * spin)]) or 1) * .22
    t = np.arange(m) / SR
    r = rng_of(250)
    # rubber: a squeal that slides with how hard it is being asked, two tyres of it that do not agree, and the scrub under them
    grip = np.interp(t, (0, .15, go, go + .3, go + 1.2, spin - .3, spin, spin + .3, stop - .1, stop + .15, n), (0, .8, .9, 1, .75, .8, .95, 1, 1, 0, 0))
    wander = lp(r.normal(0, 1, m), 5)
    wander /= np.max(np.abs(wander))
    rub = np.zeros(m)
    for k, (f0, a) in enumerate(((760, 1), (905, .75))):
        f = f0 * (1 + .16 * wander * (1 if k == 0 else -.8) + .10 * (grip - .8)) + 20 * np.sin(TAU * (16 + 3 * k) * t)
        ph = TAU * np.cumsum(f) / SR
        rub += a * (np.sin(ph) + .4 * np.sin(2 * ph + .5) + .18 * np.sin(3 * ph + 1.1))
    rough = np.clip(.75 + lp(r.normal(0, 1, m), 22) * 5, .25, 1.35)
    scrub = bp(r.normal(0, 1, m), 350, 5200)
    rub = (rub * rough * .10 + scrub * .13) * grip ** 1.3
    y = mix(eng * np.interp(t, (0, .06, stop + 1.0, n), (0, 1, .8, 0)), rub)
    for k, x in enumerate((.02, .35, .65, go, go + .3, go + .75, go + 1.55, go + 2.35, go + 3.1, go + 3.85, stop + .05, stop + .22, stop + .42)):
        y = mix(y, at(G.bang(.5, 1.0 + .3 * (k % 2), seed=251 + k), x, .5))
    y = mix(y, at(G.bov(1.0), stop - .02, .35))
    return soft(reverb(y[:m], sec=1.6, wet=.16, pre=.03, dark=3600, seed=250), 1.3)


def wave():
    """Its purple, all the way to the walls."""
    n = 3.0
    t = tt(n)
    sub = np.sin(TAU * np.cumsum(np.interp(t, (0, .5, n), (74, 49, 47))) / SR) * np.exp(-t * 1.3) * 1.3
    synth = sweep_lp(saw(np.cumsum(np.full(len(t), TAU * 98.0)) / SR) + saw(np.cumsum(np.full(len(t), TAU * 98.8)) / SR) + .6 * saw(np.cumsum(np.full(len(t), TAU * 146.8)) / SR), np.interp(t, (0, .1, .8, n), (300, 3800, 900, 300))) * np.exp(-t * 1.4) * .4
    air = sweep_bp(noise(n, 260), np.interp(t, (0, .7, n), (400, 3400, 900)), .8) * np.interp(t, (0, .1, .8, n), (0, .9, .4, 0))
    return reverb(mix(sub, synth, air, choir([196, 293.7, 392], 2.2, 'oo', 3, .3, 261) * .5), sec=3.2, wet=.4, pre=.04, dark=4200, seed=260)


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


MADE = {f.__name__: f for f in (hush, step, out, clunk, wind, weed, gold, ember, ring, charge, burst, column, boom, dragons, quench, wing, whistle, sputter, creak, bumper, pat, lift, fold, ball, purple, bolt, opened, fall, slam, drift, wave, wipe,
                                gust)} | {'note1': lambda: note(1), 'note2': lambda: note(2)}


def main():
    s = read_sounds()
    os.makedirs(os.path.join(ASSETS, 'sounds/god'), exist_ok=True)
    only = sys.argv[sys.argv.index('--only') + 1].split(',') if '--only' in sys.argv else MADE
    for name in [k for k in s if k.startswith('god.') and k[4:] not in MADE]:
        del s[name]
    for name, make in MADE.items():
        if name not in only:
            continue
        write_ogg(os.path.join(ASSETS, 'sounds/god/%s.ogg' % name), make(), 0.9)
        s['god.' + name] = {'category': 'neutral', 'sounds': [{'name': 'papon:god/' + name, 'attenuation_distance': 64}]}
    write_sounds(s)
    print(len(MADE), 'sounds')


if __name__ == '__main__':
    main()
