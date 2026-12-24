"""The knockdown's and the arrival's own sounds (boss/SaltCues, boss/WakeCues): a heart, blood on dirt, a neck, an apron coming off, salt; and his coliseum with
nobody awake in it: a cricket, thirteen noses, a very big spatula on a very small singer.
  python3.11 tools/gen_salt_sounds.py [--only a,b] [--events: only the names]"""
import os
import sys

import numpy as np

from geo_util import ASSETS, read_sounds, write_sounds
from sfx import SR, TAU, bell, bp, braam, crackle, drum, fade, hp, lp, mix, norm, rattle, reverb, rng_of, soft, sweep_bp, sweep_lp, tt, voice


def noise(sec, seed):
    return rng_of(seed).normal(0, 1, len(tt(sec)))


def blow():
    """All of it stops at once: one hit you feel, and what it leaves in the ears."""
    t = tt(1.6)
    crack = bp(noise(1.6, 1), 700, 5200) * np.exp(-t * 42)
    return reverb(soft(mix(1.3 * drum(46, 1.6, 1.4, 2), .9 * crack, .5 * lp(noise(1.6, 3), 160) * np.exp(-t * 6)), 2.6), sec=1.6, wet=.22, dark=1800, seed=4)


def ring():
    """The ringing after it, coming up as everything else goes; and going."""
    t = tt(3.4)
    e = np.clip(t / .25, 0, 1) * np.exp(-np.clip(t - .4, 0, None) * 1.15)
    y = sum(a * np.sin(TAU * f * t + a) for f, a in ((2960, .5), (2966, .4), (4410, .16)))
    return (y * .5 + .5 * lp(noise(3.4, 5), 240) * .8) * e


def heart():
    t = tt(.62)
    one = lambda at, f, a: a * np.sin(TAU * f * np.clip(t - at, 0, None) * (1 + .5 * np.exp(-np.clip(t - at, 0, None) * 40))) * np.exp(-np.clip(t - at, 0, None) * 17) * (t >= at)
    return lp(soft(mix(one(.0, 54, 1.0) + one(.19, 47, .8), .25 * lp(noise(.62, 7), 130) * np.exp(-t * 12)), 1.8), 420)


def cough():
    """Not much of one. Wet."""
    t = tt(.34)
    wet = bp(noise(.34, 11), 380, 1500) * np.exp(-np.abs(t - .05) * 26) * (1 + .7 * np.sin(TAU * 43 * t))
    return mix(wet, .6 * bp(noise(.34, 12), 1500, 4200) * np.exp(-np.abs(t - .035) * 60), .5 * lp(noise(.34, 13), 260) * np.exp(-t * 18))


def drip():
    t = tt(.26)
    f = 520 + 900 * np.clip((t - .015) / .05, 0, 1)
    plip = np.sin(np.cumsum(TAU * f / SR)) * np.exp(-np.clip(t - .015, 0, None) * 42) * (t > .012)
    return reverb(mix(.8 * plip, .6 * bp(noise(.26, 15), 900, 3800) * np.exp(-t * 95), .5 * lp(noise(.26, 16), 300) * np.exp(-t * 60)), sec=.7, wet=.18, dark=3000, seed=17)


def rip():
    """Strings, then cloth."""
    t = tt(.62)
    snap = sum(np.roll(hp(noise(.62, 20 + i), 2200) * np.exp(-t * 170), int(SR * at)) * a for i, (at, a) in enumerate(((.0, 1.0), (.045, .8))))
    tear = sweep_bp(noise(.62, 23), 900 + 2600 * np.clip(t / .3, 0, 1), .9) * np.exp(-np.abs(t - .16) * 9) * (.55 + .45 * np.sign(np.sin(TAU * (60 + 70 * t) * t)))
    flap = lp(noise(.62, 24), 500) * np.exp(-np.abs(t - .34) * 22) * .8
    return mix(snap, 1.1 * tear, flap)


def crack():
    t = tt(.3)
    y = np.zeros(len(t))
    for i, (at, a) in enumerate(((.0, 1.0), (.017, .7), (.041, .95), (.058, .45), (.09, .3))):
        k = np.clip(t - at, 0, None)
        y += a * (t >= at) * (np.sin(TAU * (1150 - 120 * i) * k) * np.exp(-k * 240) + .9 * bp(noise(.3, 30 + i), 900, 5200) * np.exp(-k * 260) + .6 * np.sin(TAU * 210 * k) * np.exp(-k * 95))
    return reverb(y, sec=.6, wet=.14, dark=4200, seed=36)


def snap():
    """Two fingers of his, in an empty place."""
    t = tt(.2)
    k = np.clip(t - .02, 0, None)
    y = .25 * bp(noise(.2, 40), 1800, 4200) * (t < .02) + (t >= .02) * (1.1 * bp(noise(.2, 41), 1500, 6400) * np.exp(-k * 130) + .7 * np.sin(TAU * 1720 * k) * np.exp(-k * 120) + .5 * lp(noise(.2, 42), 600) * np.exp(-k * 90))
    return reverb(y, sec=1.5, wet=.26, pre=.035, dark=4400, seed=43)


def fall():
    """Something the size of him on its way down."""
    t = tt(.75)
    f = 1500 * (.24 ** (t / .75))
    whistle = np.sin(np.cumsum(TAU * f * (1 + .012 * np.sin(TAU * 7 * t)) / SR)) * .5
    air = sweep_bp(noise(.75, 45), 2400 - 1900 * t / .75, .7)
    return fade(mix(whistle, .9 * air) * np.clip(t / .5, 0, 1) ** 1.4, .01, .03)


def stop():
    """It pulls up, all glass and tin."""
    t = tt(1.5)
    glass = sum(a * np.sin(TAU * f * t) * np.exp(-t * d) for f, a, d in ((1318, .8, 3.4), (2093, .55, 4.4), (3322, .35, 6), (4980, .2, 9)))
    return reverb(mix(glass * .8, .7 * drum(74, 1.0, .5, 46), (rattle(.5, 26, 47, 3000, 9500), .04, .5)), sec=1.6, wet=.25, dark=6000, seed=48)


def pour(sec=2.95):
    """Salt out of holes the size of a fist: a rush of it, with the shaking in it, and the grains that hit him."""
    t = tt(sec)
    shake = .55 + .45 * np.abs(np.sin(TAU * 3.85 * t))
    rush = bp(noise(sec, 50), 2600, 10500) * shake + .35 * bp(noise(sec, 51), 900, 2600) * shake
    grains = crackle(len(t), 330, 1.0, 52, 3200)
    y = .5 * rush + .8 * norm(grains, 1)
    return fade(y, .05, .35)


def glow(sec=3.3):
    """What it is doing to him: a chord that opens up."""
    t = tt(sec)
    y = sum(a * np.sin(TAU * f * t + i) * (1 + .25 * np.sin(TAU * (3.1 + .4 * i) * t + i)) for i, (f, a) in enumerate(((220, .8), (330, .6), (440, .55), (554, .45), (660, .4), (880, .3), (1320, .16))))
    sparkle = hp(crackle(len(t), 26, 1, 55, 5000), 5000)
    return reverb(fade((y * .4 + .3 * norm(sparkle, 1)) * np.clip(t / sec, 0, 1) ** 1.1, .3, .12), sec=1.6, wet=.35, dark=6500, seed=56)


def into():
    """All of it, into him: backwards."""
    t = tt(.5)
    y = sweep_bp(noise(.5, 58), 500 + 5200 * (t / .5) ** 2, .8) * (t / .5) ** 3
    return fade(mix(y, .6 * np.sin(np.cumsum(TAU * (120 + 520 * (t / .5) ** 2) / SR)) * (t / .5) ** 3), .01, .012)


def bake():
    """Golden: a struck pan, a brass hit under it, and the hiss of a very hot potato."""
    t = tt(2.6)
    hiss = bp(noise(2.6, 62), 2600, 9000) * np.exp(-np.clip(t - .05, 0, None) * 2.0) * .5
    return reverb(soft(mix(1.2 * drum(50, 1.4, 1.2, 63), .7 * norm(bell(330, 2.4, 64, 1.3), 1), .85 * norm(braam((82.4, 123.5, 164.8), 2.2, seed=65), 1), hiss), 1.7), sec=2.0, wet=.22, dark=5200, seed=66)


def rumble():
    """What is coming up in him (0.7 s of it)."""
    t = tt(.78)
    k = (t / .78) ** 2
    y = lp(noise(.78, 70), 190) * 2.2 * k + .8 * np.sin(np.cumsum(TAU * (38 + 46 * k) / SR)) * k + .35 * sweep_bp(noise(.78, 71), 300 + 2600 * k, .6) * k
    return fade(soft(y, 1.6), .01, .012)


def free():
    """He lets it go, and there is no voice in it: the ground, the air leaving, and everything he was sprinkled with ringing."""
    n = 4.2
    t = tt(n)
    wind = sweep_bp(noise(n, 71), 260 + 2600 * np.exp(-t * 1.1), .9) * np.minimum(1, t / .05) * np.exp(-t * .75)
    ring_ = sum(np.sin(TAU * f * t + i) * np.exp(-t * (1.1 + .25 * i)) for i, f in enumerate((174.6, 261.6, 349.2, 523.3, 698.5))) * .16 * np.minimum(1, t / .25)
    return reverb(soft(mix(1.5 * drum(38, 2.8, 1.2, 73), .7 * drum(61, 1.2, 1.0, 74), .95 * wind, ring_, .8 * lp(noise(n, 75), 110) * np.exp(-t * .8)), 2.4), sec=2.4, wet=.28, dark=4600, seed=76)


def dive():
    """A potato, out of the sky."""
    t = tt(1.75)
    k = t / 1.75
    y = sweep_bp(noise(1.75, 80), 420 + 1700 * k ** 1.5, .8) * (.25 + .75 * k ** 1.6) + .3 * np.sin(np.cumsum(TAU * (880 * .36 ** k) / SR)) * k
    return fade(y, .15, .02)


def land():
    t = tt(1.8)
    sand = bp(noise(1.8, 82), 600, 5200) * np.exp(-np.abs(t - .06) * 5.5) * .55
    return reverb(soft(mix(1.4 * drum(40, 1.6, 1.3, 83), sand, .8 * lp(noise(1.8, 84), 110) * np.exp(-t * 4)), 2.4), sec=2.0, wet=.25, dark=2600, seed=85)


def cricket():
    """One of them."""
    t = tt(.5)
    y = np.zeros(len(t))
    for i in range(4):
        k = t - .02 - .062 * i
        y += (np.sin(TAU * 4520 * t) + .35 * np.sin(TAU * 9040 * t)) * np.exp(-((k - .016) / .011) ** 2) * (.6 + .13 * i)
    return reverb(y, sec=1.4, wet=.3, pre=.04, dark=7500, seed=88)


def ahem():
    """Somebody, high up at the back."""
    n = .62
    t = tt(n)
    at = lambda a, b: np.exp(-((t - a) / b) ** 2)
    throat = lp(np.sign(np.sin(np.cumsum(TAU * (118 - 24 * t) / SR))) * .5, 900)
    y = (bp(noise(n, 90), 500, 2600) * .9 + bp(throat, 380, 1500)) * (at(.09, .035) + .9 * at(.34, .055))
    return reverb(y, sec=2.0, wet=.5, pre=.05, dark=2600, seed=91)


def snore(big=False, seed=94):
    """In, through everything in there; and out, in a little whistle (the big one: in his lips)."""
    a, b = (1.15, 1.0) if big else (.85, .75)
    ti, to = tt(a), tt(b)
    rate = 21 if big else 29
    flap = np.clip(np.sin(TAU * rate * ti * (1 + .12 * ti / a)), 0, 1) ** 1.6
    f0 = 72 if big else 104
    buzz = lp(np.sign(np.sin(TAU * f0 * ti)) * .5, 1200)
    e = np.sin(np.pi * np.clip(ti / a, 0, 1)) ** .7 * (.55 + .45 * ti / a)
    y = (.9 * bp(noise(a, seed), 220 if big else 360, 1500 if big else 2300) + .8 * bp(buzz, 160, 1100)) * (.25 + .9 * flap) * e
    if big:
        out = bp(noise(b, seed + 1), 260, 1500) * np.clip(np.sin(TAU * (17 - 5 * to / b) * to), 0, 1) ** 2 * 1.3 * np.exp(-to * 1.8)
    else:
        out = (.55 * np.sin(np.cumsum(TAU * (1250 - 520 * to / b) * (1 + .02 * np.sin(TAU * 6 * to)) / SR)) + .5 * bp(noise(b, seed + 1), 900, 2600)) * np.sin(np.pi * np.clip(to / b, 0, 1)) ** 1.2 * .45
    return reverb(mix(y, (out, a + .1)), sec=.9, wet=.16, dark=2800, seed=seed + 2)


def echo():
    """His own "MAESTRO?!", round an empty bowl (from the built line)."""
    import librosa
    y, _ = librosa.load(os.path.join(ASSETS, 'sounds/voice/boss2/maestro.ogg'), sr=SR)
    y = fade(y[int(1.22 * SR):int(2.12 * SR)], .02, .05)
    out = mix(*[(lp(y, 2600 / (1 + .5 * i)), .2 + .5 * i, .62 ** i) for i in range(5)])
    w = reverb(out, sec=2.4, wet=.6, pre=.06, dark=2200, seed=99)
    return fade(w, .005, .4)


def steam():
    """A kettle."""
    t = tt(1.15)
    e = np.clip(t / .06, 0, 1) * np.exp(-np.clip(t - .55, 0, None) * 5)
    f = 1900 + 900 * np.clip(t / .35, 0, 1)
    return (.9 * hp(noise(1.15, 101), 2600) + .5 * (np.sin(np.cumsum(TAU * f / SR)) + .5 * np.sin(np.cumsum(TAU * 1.5 * f / SR)))) * e


def draw():
    """The big spatula, out from wherever he keeps it."""
    t = tt(1.1)
    slide = sweep_bp(noise(1.1, 104), 2400 + 4200 * np.clip(t / .3, 0, 1), .5) * np.exp(-np.abs(t - .16) * 12)
    sing = sum(a * np.sin(TAU * f * t) * np.exp(-np.clip(t - .3, 0, None) * d) for f, a, d in ((1870, .5, 5), (3020, .4, 6.5), (4710, .25, 9))) * np.clip((t - .24) / .05, 0, 1)
    return reverb(mix(slide, .7 * sing), sec=1.0, wet=.2, dark=7000, seed=105)


def bonk():
    """Sheet steel, on straw, on potato."""
    t = tt(1.5)
    bend = 1 - .10 * np.exp(-t * 14)
    pan = sum(a * np.sin(np.cumsum(TAU * f * bend / SR)) * np.exp(-t * d) for f, a, d in ((392, 1.0, 5.5), (587, .8, 6.5), (931, .5, 8), (1480, .35, 11), (2390, .2, 16)))
    head = np.sin(np.cumsum(TAU * (310 * np.exp(-t * 16) + 120) / SR)) * np.exp(-t * 17)
    return reverb(soft(mix(.9 * pan, 1.3 * head, .7 * bp(noise(1.5, 108), 700, 5000) * np.exp(-t * 80)), 1.5), sec=1.8, wet=.26, pre=.03, dark=5000, seed=109)


def clatter():
    """Something of theirs, on boards."""
    y = [(np.exp(-tt(.2) * (30 + 9 * i)) * (np.sin(TAU * (310 + 140 * i) * tt(.2)) + .8 * bp(noise(.2, 112 + i), 600, 4200) * np.exp(-tt(.2) * 70)), at, a) for i, (at, a) in enumerate(((0, 1), (.09, .7), (.15, .5), (.23, .55), (.28, .3)))]
    return reverb(mix(*y), sec=.9, wet=.18, dark=3600, seed=118)


def hat():
    """Straw, on; a pat."""
    t = tt(.32)
    return mix(sweep_bp(noise(.32, 120), 2200 - 900 * t / .32, .8) * np.exp(-np.abs(t - .07) * 24), (.9 * drum(120, .2, .5, 121), .13), (.5 * bp(noise(.12, 122), 1200, 4200) * np.exp(-tt(.12) * 60), .13))


def valves():
    """Three of them, and the spit out."""
    t = tt(.5)
    click = lambda i: (np.sin(TAU * (1900 + 260 * i) * tt(.05)) * np.exp(-tt(.05) * 130) + .7 * hp(noise(.05, 124 + i), 3000) * np.exp(-tt(.05) * 170), .07 * i + (.05 if i > 2 else 0), .8)
    return reverb(mix(*[click(i) for i in range(5)], (.35 * bp(noise(.16, 130), 1800, 6000) * np.sin(np.pi * tt(.16) / .16), .34)), sec=.7, wet=.16, dark=6000, seed=131)


def boot():
    """A chair's last."""
    t = tt(.9)
    split = sum((lambda k: a * (t >= at) * (bp(noise(.9, 134 + i), 500, 4600) * np.exp(-k * 60) + .6 * np.sin(TAU * (260 - 30 * i) * k) * np.exp(-k * 30)))(np.clip(t - at, 0, None)) for i, (at, a) in enumerate(((0, 1), (.03, .8), (.075, .5))))
    return reverb(soft(mix(1.2 * drum(78, .8, 1.1, 133), split, (rattle(.4, 14, 138, 700, 3800), .1, .7)), 1.8), sec=1.2, wet=.2, dark=3800, seed=139)


ALL = {'blow': (blow, .95), 'ring': (ring, .45), 'heart': (heart, .95), 'cough': (cough, .6), 'drip': (drip, .6), 'rip': (rip, .85), 'crack': (crack, .8), 'snap': (snap, .85), 'fall': (fall, .7), 'stop': (stop, .85),
       'pour': (pour, .6), 'glow': (glow, .5), 'in': (into, .85), 'bake': (bake, .95), 'rumble': (rumble, .9), 'free': (free, .97), 'dive': (dive, .75), 'land': (land, .97), 'cricket': (cricket, .5), 'ahem': (ahem, .4),
       'snore': (snore, .6), 'snore_big': (lambda: snore(True, 97), .85), 'echo': (echo, .7), 'steam': (steam, .6), 'draw': (draw, .7), 'bonk': (bonk, .97), 'clatter': (clatter, .7), 'hat': (hat, .6), 'valves': (valves, .5), 'boot': (boot, .95)}

if __name__ == '__main__':
    only = sys.argv[sys.argv.index('--only') + 1].split(',') if '--only' in sys.argv else list(ALL)
    s = read_sounds()
    for name, (make, peak) in ALL.items():
        if '--events' not in sys.argv and name in only:
            y = make()
            write_to = os.path.join(ASSETS, 'sounds/finale/salt_%s.ogg' % name)
            from sfx import write_ogg
            write_ogg(write_to, y, peak)
            print('salt.%-10s %.2f s' % (name, len(y) / SR))
        s['salt.' + name] = {'category': 'neutral', 'sounds': [{'name': 'papon:finale/salt_' + name, 'attenuation_distance': 64}]}
    write_sounds(s)
