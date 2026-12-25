"""Scene 7's own sounds (boss/DeathCues): the last blow, and a ringing where the world was; a trumpet, out of a hand, on stone; one arm pulling a man over sand; somebody who does not
want to be heard crying; a key; a sky nobody is holding, and its weather; you, sat down, and nothing at all; two serpents, going up; a morning; his name, one small voice first and
then every seat in the house (takes of tools/gen_band_voice.py: p5_name, p5_chant), hats, flowers, and a piece of paper.
python3.11 tools/gen_end_sounds.py [name ...]"""
import json
import os
import sys

import numpy as np

from gen_god_sounds import at, hit, metal, noise, string
from gen_tale_sounds import ease
from geo_util import ASSETS, read_sounds, write_sounds
from sfx import SR, TAU, bell, bp, braam, choir, crackle, drum, fade, hp, lp, mix, reverb, rng_of, soft, sweep_bp, sweep_lp, tt, voice, write_ogg

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
TAKES = os.path.join(ROOT, 'tools/.cache/band_voice/takes')
A_MAJOR, D_MAJOR = [220.0, 277.2, 329.6, 440.0], [146.8, 220.0, 293.7, 370.0]


def curve(t, *points):
    return np.interp(t, [p[0] for p in points], [p[1] for p in points])


def blow():
    """All of it, once; and then from the bottom of a well."""
    n = 2.8
    x = mix(1.5 * drum(38, 2.0, 1.4, 1), braam([36.7, 55, 73.4], 2.4, (300, 5200, 300), 2) * 1.1, hit(.5, 9, 3, 200, 9000) * 1.6, at(metal(1.2, ((180, 1), (311, .7), (523, .4)), 4, 6), .01, .7))
    x = np.concatenate([x, np.zeros(max(0, int(n * SR) - len(x)))])[:int(n * SR)]
    return fade(sweep_lp(soft(x, 1.8), curve(tt(n), (0, 15000), (.12, 15000), (.5, 420), (n, 160))), .001, .5)


def ringing():
    n = 6.5
    t = tt(n)
    tone = (np.sin(TAU * 3135 * t) + .7 * np.sin(TAU * 3151 * t) + .25 * np.sin(TAU * 4702 * t)) * curve(t, (0, 0), (.35, 1), (2, .7), (n, 0)) * .16
    return tone + lp(noise(n, 11), 130) * curve(t, (0, 0), (.6, 1), (4.5, .8), (n, 0)) * 2.6


def land():
    return reverb(mix(1.4 * drum(44, 1.2, .6, 21), hit(.5, 9, 22, 200, 2600) * 1.3, at(hit(.9, 5, 23, 900, 5200), .03, .6), at(drum(52, .6, .3, 24), .30, .5)), sec=1.8, wet=.2, pre=.03, dark=2600, seed=21)


def breath():
    """In, through what is broken."""
    n = .95
    t = tt(n)
    rag = .6 + .9 * np.abs(lp(noise(n, 31), 22)) * 9
    return sweep_bp(noise(n, 32), curve(t, (0, 700), (.7, 2100), (n, 1500)), .5) * rag * curve(t, (0, 0), (.15, .35), (.78, 1), (.88, .2), (n, 0)) + lp(noise(n, 33), 260) * curve(t, (0, 0), (.7, .8), (n, 0))


def drag():
    """A body over sand, by one arm."""
    n = 1.05
    t = tt(n)
    pull = curve(t, (0, 0), (.10, .5), (.32, 1), (.62, .7), (.85, .15), (n, 0))
    grains = crackle(len(t), 240, .8, 41, 1200)
    return mix((bp(noise(n, 42), 260, 1900) * (.7 + 5 * lp(noise(n, 43), 14)) + grains) * pull, at(hit(.2, 30, 44, 90, 700), .02, 1.4))


def fall():
    return mix(1.1 * drum(58, .6, .35, 51), hit(.35, 13, 52, 160, 1500) * 1.2, at(hit(.6, 7, 53, 1000, 4600), .04, .45))


def one_drum():
    """The four pictures of it are on this."""
    return reverb(mix(1.7 * drum(41, 1.8, 1.2, 61), .7 * drum(82, .8, .8, 62), at(1.2 * drum(41, 1.4, .8, 63), .8, .75)), sec=2.6, wet=.34, pre=.02, dark=3400, seed=61)


def warm():
    n = 5.0
    t = tt(n)
    strings = sum(lp(voice(f, n, 'oo', rise=1.2, seed=70 + i, breath=.02), 2200) / (1 + .2 * i) for i, f in enumerate(D_MAJOR))
    return reverb(mix(strings * curve(t, (0, 0), (1.4, 1), (3.0, .85), (n, 0)) * .5, at(bell(587.3, 2.6, 75, .3), 1.0, .10)), sec=2.6, wet=.4, pre=.04, dark=3400, seed=70)


def key():
    """Steel on steel, and a little wooden potato."""
    y = mix(*(at(metal(.8, ((2210 + 90 * i, .7), (3180 - 40 * i, .6), (4870, .4), (6120 + 60 * i, .25)), 91 + i, 3.4), s, g) for i, (s, g) in enumerate(((0, 1), (.07, .55), (.16, .7), (.31, .35), (.47, .2)))))
    return reverb(mix(y, at(hit(.06, 70, 97, 500, 1800), .10, .8)), sec=1.0, wet=.16, pre=.01, dark=7000, seed=91)


def give():
    """Into your hand, and the hand shut on it."""
    return mix(hit(.14, 34, 101, 180, 1500) * 1.4, at(key(), .02, .5), at(drum(110, .3, .2, 102), .0, .6), at(hit(.3, 14, 103, 700, 3600), .10, .35))


def lift():
    """Cloth, and a weight (scene 8's: boss/ShopCues)."""
    n = 1.0
    t = tt(n)
    return bp(noise(n, 111), 350, 3200) * (.3 + 7 * np.clip(lp(noise(n, 112), 9), 0, 1)) * curve(t, (0, 0), (.2, 1), (.7, .6), (n, 0))


def lurch():
    """What the sky hangs on, slipping."""
    n = 3.6
    t = tt(n)
    f = curve(t, (0, 92), (.35, 61), (1.4, 48), (n, 41))
    groan = sum(np.sin(np.cumsum(TAU * f * r / SR) + 2.2 * np.sin(TAU * 7.3 * r * t)) / (1 + i) for i, r in enumerate((1, 1.51, 2.03, 3.1)))
    return reverb(mix(soft(groan * curve(t, (0, 0), (.05, 1), (1.6, .7), (n, 0)), 1.6), 1.4 * drum(36, 1.6, 1, 121), at(crackle(int(2.2 * SR), 26, .5, 122, 500), .2), lp(noise(n, 123), 180) * curve(t, (0, 0), (.1, 2.2), (n, 0))), sec=3.0, wet=.34, pre=.03, dark=2400, seed=121)


def wind():
    n = 6.0
    t = tt(n)
    gust = curve(t, (0, 0), (.5, 1), (1.5, .55), (2.6, 1.0), (4.0, .6), (n, 0))
    howl = sweep_bp(noise(n, 141), 520 + 260 * np.sin(TAU * .31 * t) + 160 * np.sin(TAU * .77 * t + 1), .16) * 2.4
    return (howl + bp(noise(n, 142), 900, 6500) * .35 + lp(noise(n, 143), 260) * 1.2) * gust


def cold():
    """What was warm in it, gone out, and the frost getting to the gold."""
    n = 3.0
    t = tt(n)
    hiss = hp(noise(n, 151), 2600) * curve(t, (0, .5), (.5, .32), (1.4, .05), (n, 0))
    ice = crackle(len(t), 34, .9, 152, 3200) * curve(t, (0, 0), (.9, .3), (1.8, 1), (n, 0))
    tick = mix(*(at(metal(.7, ((1870 + 140 * i, .5), (2960, .4), (4410, .3)), 153 + i, 6), 1.0 + .42 * i, .5 - .1 * i) for i in range(4)))
    return reverb(mix(hiss, ice, tick * .5), sec=2.0, wet=.3, pre=.02, dark=8000, seed=151)


def step():
    """A slab of stone up out of nothing, into its place."""
    n = .5
    t = tt(n)
    rub = bp(noise(n, 161), 140, 900) * curve(t, (0, 0), (.3, .7), (.4, 0), (n, 0))
    return reverb(mix(rub, at(mix(1.3 * drum(74, .5, .9, 162), hit(.2, 26, 163, 300, 2600)), .40)), sec=1.2, wet=.22, pre=.02, dark=3600, seed=161)


def sit():
    """Velvet; old gold taking a weight; and under it, the whole building."""
    return reverb(mix(hit(.4, 10, 171, 150, 900) * 1.3, at(hit(.05, 60, 172, 700, 3000), .10, .5), at(1.3 * drum(34, 2.4, .5, 173), .16), at(bell(98, 3.4, 174, .5), .16, .35)), sec=2.6, wet=.3, pre=.03, dark=2800, seed=171)


def still():
    """Everything there was to hear, drawn in, and cut."""
    n = 4.0
    t = tt(n)
    suck = sweep_bp(noise(n, 181), curve(t, (0, 300), (.42, 5200), (n, 5200)), .7) * np.where(t < .43, (t / .43) ** 2.4, 0) * 1.6
    after = (np.sin(TAU * 1244.5 * t) + .6 * np.sin(TAU * 1249 * t) + .3 * np.sin(TAU * 1866 * t)) * curve(t, (0, 0), (.45, 0), (1.0, .10), (2.6, .07), (n, 0))
    return suck + after


def turn():
    """Two very long things, both looking the same way."""
    n = 2.6
    t = tt(n)
    scales = crackle(len(t), 90, .8, 191, 1400) * curve(t, (0, 0), (.4, 1), (1.2, .5), (n, 0))
    growl = lp(sum(np.sin(TAU * 43 * k * t + 1.5 * np.sin(TAU * 21 * t)) / k for k in range(1, 7)), 420) * (.6 + .4 * np.sign(np.sin(TAU * 19 * t))) * curve(t, (0, 0), (.7, 1), (1.8, .7), (n, 0))
    return reverb(mix(scales, growl * 1.1), sec=2.8, wet=.4, pre=.06, dark=2800, seed=191)


def ring():
    """Round, and faster, until it is one note."""
    n = 4.4
    t = tt(n)
    rate = curve(t, (0, 1.6), (2.4, 7), (3.4, 16), (n, 24))
    ph = np.cumsum(rate) / SR
    f = curve(t, (0, 146.8), (3.4, 293.7), (n, 440))
    tone = sum(np.sin(np.cumsum(TAU * f * r / SR)) * g for r, g in ((1, 1), (1.5, .5), (2, .5), (3, .25), (4, .16)))
    whirl = sweep_bp(noise(n, 221), f * 7, .4) * (.35 + .65 * (.5 + .5 * np.sin(TAU * ph)) ** 2)
    return reverb(mix(whirl * 1.6 * curve(t, (0, 0), (.3, .7), (3.4, 1), (n, 0)), tone * (.5 + .5 * np.sin(TAU * ph + 1)) * curve(t, (0, 0), (1.2, .22), (3.4, .7), (4.1, .5), (n, 0))), sec=2.4, wet=.34, pre=.02, dark=6000, seed=221)


def eclipse():
    """It shuts. One breath, the whole world's."""
    n = 3.4
    t = tt(n)
    oh = choir([73.4, 110, 146.8, 220], n, 'oh', 3, .5, 231) * curve(t, (0, 0), (.5, 1), (1.2, .5), (n, 0)) * .8
    held = sweep_bp(noise(n, 232), curve(t, (0, 500), (1.3, 1900), (n, 1900)), .5) * curve(t, (0, 0), (1.25, .8), (1.34, 0), (n, 0))
    return reverb(mix(bell(61.7, 4.4, 233, .6) * .9, oh, held * .7, 1.2 * drum(33, 2.2, .7, 234)), sec=3.6, wet=.4, pre=.05, dark=2400, seed=231)


def birds(n, seed, k):
    r = rng_of(seed)
    out = np.zeros(int(n * SR))
    for _ in range(k):
        s, base, notes = r.uniform(.3, n - 1.4), r.uniform(2300, 4300), r.integers(2, 6)
        for j in range(notes):
            d = r.uniform(.06, .13)
            q = tt(d)
            f = base * (1 + r.uniform(-.12, .16)) * (1 + .22 * np.sin(np.pi * q / d) * r.choice([-1, 1]))
            c = np.sin(np.cumsum(TAU * f / SR)) * np.sin(np.pi * q / d) ** 1.4 * r.uniform(.3, 1)
            a = int((s + j * .15) * SR)
            out[a:a + len(c)] += c[:max(0, len(out) - a)]
    return out


def morning():
    n = 9.0
    t = tt(n)
    e = curve(t, (0, 0), (1.5, 1), (6.5, .8), (n, 0))
    air = lp(noise(n, 351), 700) * .30 * (1 + 4 * lp(noise(n, 352), .6))
    low = lp(voice(146.8, n, 'oo', rise=2, seed=354, breath=.02) + .6 * voice(220, n, 'oo', rise=2, seed=355, breath=.02), 1500) * e * .22
    return mix(reverb((birds(n, 353, 13) * .16 + air) * e, sec=2.6, wet=.4, pre=.05, dark=6500, seed=351), low)


def asleep():
    """Two of them, on the arms of a chair."""
    def purr(f, s):
        n = 1.7
        t = tt(n)
        return (lp(noise(n, s), 700) * (.5 + .5 * np.sin(TAU * f * t)) ** 2 * 2.4 + bp(noise(n, s + 1), 700, 2200) * .22) * np.sin(np.pi * t / n) ** 1.3
    return mix(purr(23, 361), at(purr(27, 363), .75, .85))


def load(name):
    import librosa
    y, _ = librosa.load(os.path.join(TAKES, name + '.wav'), sr=SR, mono=True)
    return y / (np.abs(y).max() + 1e-9)


def tuned(y, semis):
    import librosa
    return librosa.effects.pitch_shift(y, sr=SR, n_steps=semis)


def said(name):
    """The takes of his name in pieces, a "Papon" each."""
    import librosa
    out = []
    for k in range(6):
        if not os.path.exists(os.path.join(TAKES, '%s_%d.wav' % (name, k))):
            continue
        y = load('%s_%d' % (name, k))
        for a, b in librosa.effects.split(y, top_db=26, frame_length=2048, hop_length=256):
            if .32 * SR < b - a < 1.5 * SR:
                out.append((k, a, b, y[max(0, a - int(.02 * SR)):b + int(.06 * SR)]))
    return out


BEAT = 60 / 95.7                              # his last song's
NAMES = 25.2                                  # about where in it all of them come in (DeathCues: end.all)


def name():
    """One small voice, up in the stands, on its own: twice."""
    p = sorted(said('p5_name'), key=lambda q: abs(len(q[3]) / SR - .8))[:2]
    y = mix(*(at(fade(tuned(q[3], 5), .01, .08), i * 4 * BEAT, 1 - .1 * i) for i, q in enumerate(p)))
    return reverb(hp(y, 180), sec=2.8, wet=.34, pre=.07, dark=4200, seed=371)


def names():
    """And then all of them, every other beat of the song, slow: a row, a stand, the house."""
    r = rng_of(381)
    pool = [q[3] for q in said('p5_chant') + said('p5_name')]
    pool = [y for y in pool if len(y) < 1.15 * SR] or pool
    voices = [tuned(pool[i % len(pool)], s) for i, s in enumerate((-4, -2.5, -1, 0, 1, 2.5, 4, 6, -5, 3, 5, -3))]
    beats = json.load(open(os.path.join(ASSETS, 'song/amor_eterno.json')))['beats']
    first = min(range(len(beats)), key=lambda k: abs(beats[k] - NAMES))
    when = [beats[first + 4 * c] - beats[first] for c in range(5)]            # (he has something to say after it)
    calls, out = len(when), np.zeros(int((when[-1] + 3) * SR))
    for c in range(calls):
        k = min(1, .30 + .30 * c)
        fallen = 1 if c < calls - 1 else .7
        for i in range(int(12 + 90 * k)):
            v = voices[int(r.integers(len(voices)))]
            a = int((when[c] + abs(r.normal(0, .035 + .02 * (1 - k)))) * SR)
            out[a:a + len(v)] += v[:max(0, len(out) - a)] * r.uniform(.4, 1) * fallen * (.5 + .5 * k)
    return reverb(soft(lp(out / (np.abs(out).max() + 1e-9) * 1.5, 7000), 1.3), sec=3.2, wet=.46, pre=.06, dark=4000, seed=381)


def hats():
    """Eight hundred hats."""
    n = 3.4
    t = tt(n)
    r = rng_of(391)
    each = mix(*(at(bp(noise(.22, 392 + i), 500, 3600) * np.hanning(int(.22 * SR)), abs(r.normal(1.2, .55)), r.uniform(.2, 1)) for i in range(120)))
    return reverb(mix(each * .5, bp(noise(n, 393), 400, 2600) * np.exp(-((t - 1.3) / .7) ** 2) * .5), sec=2.4, wet=.4, pre=.05, dark=3600, seed=391)


def bloom():
    """One flower and then all of them."""
    n = 3.6
    t = tt(n)
    y = bp(noise(n, 411), 1800, 7600) * (.4 + 6 * np.clip(lp(noise(n, 412), 9), 0, 1)) * curve(t, (0, 0), (1.4, .8), (2.4, .5), (n, 0))
    chime = mix(*(at(bell(f, 2.4, 415 + i, .6), .10 + .22 * i, .12) for i, f in enumerate((587.3, 740, 880, 1174.7, 1480, 1760))))
    return reverb(mix(y * .55, chime), sec=2.8, wet=.4, pre=.03, dark=6000, seed=411)


def away():
    """The wind has him."""
    n = 6.5
    t = tt(n)
    gust = sweep_bp(noise(n, 421), 640 + 300 * np.sin(TAU * .23 * t), .45) * curve(t, (0, 0), (1.6, 1), (3.4, .7), (n, 0))
    petals = (bp(noise(n, 422), 2400, 8200) * (.2 + 7 * np.clip(lp(noise(n, 423), 8), 0, 1)) + crackle(len(t), 30, .3, 424, 2600)) * curve(t, (0, .2), (1.2, 1), (3.2, .5), (n, 0))
    return mix(gust * 1.1, petals * .5)


def paper():
    """A coupon, coming down on sand."""
    n = 1.5
    t = tt(n)
    flap = bp(noise(n, 431), 1100, 6500) * (.5 + .5 * np.sin(TAU * curve(t, (0, 5), (1.1, 8), (n, 8)) * t)) ** 3 * curve(t, (0, 0), (.1, .8), (1.05, .35), (1.15, 0), (n, 0))
    return mix(flap, at(hit(.10, 45, 432, 600, 4200), 1.14, .9))


def horn():
    """A trumpet, out of a hand, on stone; nothing else in the house."""
    r = rng_of(501)
    hits = ((0, 1), (.21, .55), (.35, .30), (.45, .18), (.52, .10))
    brass = ((523, .9), (1187, .7), (1830, .5), (2760, .35), (3910, .25), (5230, .12))
    y = mix(*(at(mix(metal(1.5, [(f * (1 + r.uniform(-.02, .02)), g) for f, g in brass], 502 + i, 3.2), hit(.05, 80, 510 + i, 900, 6500) * 1.3), s, g) for i, (s, g) in enumerate(hits)))
    roll = bp(noise(1.0, 520), 900, 3600) * curve(tt(1.0), (0, 0), (.1, .25), (.9, 0))
    return reverb(mix(y, at(roll, .6, .5)), sec=3.4, wet=.5, pre=.06, dark=4200, seed=501)


def wet():
    """Something soft and wet, put down on stone."""
    n = .32
    t = tt(n)
    return mix(1.0 * drum(96, .2, .3, 531), hit(.16, 34, 532, 180, 1700) * 1.5, at(sweep_bp(noise(n, 533), curve(t, (0, 2600), (.1, 900), (n, 500)), .5) * curve(t, (0, 0), (.02, 1), (.12, .3), (n, 0)), .01, .9))


def sniff():
    """Up through his nose, twice, and it catches."""
    def one(d, s, hi):
        t = tt(d)
        rag = .5 + 6 * np.clip(lp(noise(d, s), 30), 0, 1)
        return (sweep_bp(noise(d, s + 1), curve(t, (0, 900), (d * .8, hi), (d, hi)), .45) * 1.2 + bp(noise(d, s + 2), 260, 700) * .5) * rag * curve(t, (0, 0), (d * .3, .7), (d * .85, 1), (d, 0))
    return reverb(mix(one(.20, 541, 2100), at(one(.30, 545, 2700), .27, .9), at(one(.42, 549, 1500), .74, .30)), sec=.8, wet=.10, pre=.01, dark=4200, seed=541)


def under():
    """Out of his own ears: the world, from under water."""
    n = 5.2
    t = tt(n)
    return lp(noise(n, 561), 150) * curve(t, (0, 0), (.5, 1), (4.4, .9), (n, 0)) * 3 + (np.sin(TAU * 58 * t) + .4 * np.sin(TAU * 87 * t)) * .14 * curve(t, (0, 0), (1.2, 1), (4.2, 1), (n, 0)) + np.sin(TAU * 2960 * t) * curve(t, (0, .05), (3, .02), (n, 0))


def storm():
    """Rain, and it is snow, and rain; what is under it does not change."""
    n = 11.5
    t = tt(n)
    e = curve(t, (0, 0), (1.2, 1), (9.0, 1), (n, 0))
    rain = (bp(noise(n, 571), 1500, 7800) * .30 + crackle(len(t), 260, .5, 572, 2600) * .5) * (.55 + .45 * np.sin(TAU * .31 * t - 1))
    low = lp(noise(n, 573), 220) * 1.6 + sweep_bp(noise(n, 574), 430 + 190 * np.sin(TAU * .19 * t), .18) * 1.3
    return (rain + low) * e


def many(n, k, seed, make):
    r, y = rng_of(seed), np.zeros(int(n * SR))
    for i in range(k):
        v = make(r, i)
        a = int(r.uniform(.0, max(.1, n - 1.2 - len(v) / SR)) * SR)
        y[a:a + len(v)] += v[:max(0, len(y) - a)] * r.uniform(.25, 1)
    return y


def weep():
    """A house trying not to, and not managing."""
    n = 5.0

    def sob(r, i):
        d, f = r.uniform(.45, 1.0), r.uniform(150, 420)
        t = tt(d)
        catches = np.clip(np.sin(TAU * r.uniform(4.5, 6.5) * t), 0, 1) ** .6
        return voice(f, d, ('oo', 'oh', 'ah')[i % 3], rise=.05, seed=600 + i, breath=.7, glide=lambda q: 1.12 - .22 * q / d) * catches * np.hanning(len(t))
    e = curve(tt(n), (0, .2), (1.2, 1), (3.4, .8), (n, 0))
    return reverb(many(n, 42, 581, sob) * e, sec=3.0, wet=.5, pre=.07, dark=3000, seed=581)


def laugh():
    """And laughing, with it still running down their faces."""
    n = 3.0

    def ha(r, i):
        f, rate, d = r.uniform(170, 460), r.uniform(4.6, 6.2), r.uniform(.6, 1.2)
        t = tt(d)
        return voice(f, d, 'ah', rise=.02, seed=700 + i, breath=.6, glide=lambda q: 1.1 - .18 * q / d) * np.clip(np.sin(TAU * rate * t), 0, 1) * curve(t, (0, .6), (.15, 1), (d, 0))
    return reverb(many(n, 46, 591, ha) * curve(tt(n), (0, .3), (.5, 1), (1.6, .7), (n, 0)), sec=2.6, wet=.44, pre=.06, dark=4200, seed=591)


def beat(name):
    """A beat of the scene, in seconds into its state (gen_boss_voice.beats)."""
    return json.load(open(os.path.join(ASSETS, 'voice/boss2.json'), encoding='utf-8'))['beats']['end.' + name] / 20


def inside():
    """All that gets to him from the last blow till he is caught, whoever we are looking at: the ringing, and his own heart, hard, and then slower, and further apart. Loudest over that arm,
    and again when he can hardly see (DeathCues: P5_FALL + 6)."""
    off = .3
    look = lambda b, d=0.0: beat(b) - off + d
    n = look('catch') + 2.6
    t = tt(n)
    swell = curve(t, (0, 0), (.5, 1), (3, .62), (look('lift'), .55), (look('knows'), .95), (look('above'), .8), (look('notyet', -.4), .42), (look('roll'), .5), (look('pov', -.5), .6), (look('pov', .8), 1), (look('tip'), 1), (look('catch', -.4), 1), (look('catch', .3), .35), (n, 0))
    tone = np.sin(TAU * 3135 * t) + .7 * np.sin(TAU * 3151 * t) + .25 * np.sin(TAU * 4702 * t) + .5 * np.sin(TAU * 2093 * t) * (.5 + .5 * np.sin(TAU * .13 * t))
    y = tone * .075 * swell + lp(noise(n, 701), 120) * 1.5 * swell
    lub, dub = lp(mix(1.5 * drum(47, .5, .28, 702), .5 * drum(94, .25, .2, 703)), 420), lp(1.1 * drum(56, .42, .25, 704), 420)
    q = .9
    while q < look('catch', 1.6):
        k = q / look('catch')
        g = .55 + .45 * float(np.interp(q, t[::2000], swell[::2000]))
        for v, d, h in ((lub, 0, 1.0), (dub, .22 + .07 * k, .8)):
            i = int((q + d) * SR)
            y[i:i + len(v)] += v[:max(0, len(y) - i)] * g * h * 1.15
        q += .62 + .95 * k ** 1.3
    return y


def quake():
    """The house, coming down: it does not stop, and now and then a piece of it goes (P5_LOOSE quake - 4, to the climb)."""
    n = beat('climb') - beat('quake') + 1.4
    t = tt(n)
    r = rng_of(711)
    e = curve(t, (0, 0), (.25, 1), (4, .75), (beat('wild') - beat('quake'), .85), (beat('wild') - beat('quake') + .6, 1), (beat('steps') - beat('quake'), .8), (n - 1.6, .5), (n, 0))
    y = lp(noise(n, 712), 95) * 4.2 * (.7 + .5 * lp(noise(n, 713), 3) * 20) + bp(noise(n, 714), 120, 420) * .55 + sweep_bp(noise(n, 715), 480 + 210 * np.sin(TAU * .17 * t), .16) * .9
    y = y * e
    q = .1
    while q < n - 2.4:
        big = r.uniform(.4, 1)
        v = mix(1.2 * drum(r.uniform(34, 52), 1.3, .8, int(q * 100)), hit(.8, 6, int(q * 77), 160, 2600) * .9, at(crackle(int(1.1 * SR), 60, .6, int(q * 55), 700) * np.linspace(1, 0, int(1.1 * SR)), .08))
        i = int(q * SR)
        y[i:i + len(v)] += v[:max(0, len(y) - i)] * big * .75
        q += r.uniform(.8, 2.1)
    return reverb(soft(y, 1.3), sec=2.4, wet=.24, pre=.03, dark=2600, seed=711)


def panic():
    """A whole house, screaming."""
    n = 7.0

    def scream(r, i):
        d, f = r.uniform(.7, 1.9), r.uniform(300, 900)
        t = tt(d)
        rise = r.uniform(.05, .25)
        return voice(f, d, ('ah', 'ah', 'eh', 'oh')[i % 4] if i % 4 != 2 else 'ah', vib=r.uniform(6, 9), vib_depth=.02, rise=.04, seed=800 + i, breath=.8, glide=lambda q: 1 + rise * np.sin(np.pi * np.clip(q / d, 0, 1)) - .28 * (q / d) ** 2) * curve(t, (0, 0), (.08, 1), (d * .7, .8), (d, 0))
    y = many(n, 130, 721, scream) * curve(tt(n), (0, .2), (.8, 1), (5.0, .7), (n, 0))
    return reverb(soft(hp(y, 200) / 3, 1.5), sec=2.8, wet=.5, pre=.06, dark=4200, seed=721)


def ascent():
    """You, going up to it: all of that goes a long way off. A drum to a step; everybody there has ever been, on one long chord and then the next, and higher; and it does not get to the last
    of them: you sit down (P5_LOOSE climb - 2, to P5_THRONE pulse)."""
    n = beat('loose_end') - beat('climb') + beat('pulse') + .1
    t = tt(n)
    chords = ((73.4, 146.8, 220, 293.7, 349.2), (58.3, 116.5, 233.1, 293.7, 349.2), (87.3, 174.6, 220, 261.6, 349.2), (65.4, 130.8, 261.6, 329.6, 392), (73.4, 146.8, 293.7, 440, 587.3), (110, 220, 277.2, 440, 659.3))
    span = n / len(chords)
    y = np.zeros(len(t) + 6 * SR)
    for i, c in enumerate(chords):
        d = span + 1.3
        k = (i + 1) / len(chords)
        v = choir(list(c[1:]), d, 'oo' if i < 1 else 'oh' if i < 3 else 'ah', 3, .8, 731 + i) * (.22 + .78 * k)
        low = lp(voice(c[0], d, 'oo', rise=.6, seed=741 + i, breath=.02), 500) * (.4 + .5 * k)
        x = tt(d)[:min(len(v), len(low))]
        w = (v[:len(x)] + low[:len(x)]) * curve(x, (0, 0), (1.0, 1), (d - 1.2, .95), (d, 0))
        j = int(max(0, i * span - .4) * SR)
        y[j:j + len(w)] += w
    hum = lp(noise(n, 751), 90) * 1.6
    y[:len(hum)] += hum * curve(t, (0, .5), (n, 1))
    for i in range(int(n / 2.25) + 1):
        k = i * 2.25 / n
        v = mix((1 + .7 * k) * drum(39, 2.0, .7 + .4 * k, 760 + i), .4 * k * drum(78, 1.0, .9, 780 + i)) * (.55 + .7 * k)
        j = int((.6 + i * 2.25) * SR)
        y[j:j + len(v)] += v[:max(0, len(y) - j)]
    y = reverb(soft(y[:len(t)] * .7, 1.2), sec=3.6, wet=.42, pre=.05, dark=4200, seed=731)[:len(t)]
    rush = sweep_bp(noise(n, 752), curve(t, (0, 300), (n - 2.6, 300), (n, 4200)), .6) * curve(t, (0, 0), (n - 2.8, 0), (n, 1)) ** 2
    return y / (np.abs(y).max() + 1e-9) + rush * .8


def pulse():
    """You sat down: once, through everything there is; it is drawn in again; and then there is nothing to be heard in the world at all (P5_THRONE pulse, to still)."""
    n, cut = 7.0, beat('still') - beat('pulse')
    t = tt(n)
    boom = mix(2.0 * drum(29, 2.4, 1.2, 771), 1.1 * drum(58, 1.4, 1.2, 772), braam([36.7, 55, 73.4, 110], 2.0, (300, 4200, 200), 773) * 1.0, hit(.7, 6, 774, 120, 5200) * 1.4, bell(73.4, 3, 775, .7) * .7)
    boom = np.concatenate([boom, np.zeros(max(0, len(t) - len(boom)))])[:len(t)]
    suck = sweep_bp(noise(n, 776), curve(t, (0, 260), (cut, 5600), (n, 5600)), .7) * np.where(t < cut, (t / cut) ** 3, 0) * 1.8
    y = (reverb(soft(boom, 1.6), sec=2.0, wet=.3, pre=.02, dark=3000, seed=771)[:len(t)] + suck) * np.where(t < cut, 1, np.exp(-(t - cut) / .012))
    after = (np.sin(TAU * 1244.5 * t) + .6 * np.sin(TAU * 1249 * t)) * curve(t, (0, 0), (cut + .3, 0), (cut + 1.4, .012), (n, 0))
    return y + after


def dive():
    """Both of them, straight down (P5_THRONE stop, to dawn)."""
    n = beat('dawn') - beat('stop') + .06
    t = tt(n)
    f = curve(t, (0, 900), (n * .5, 620), (n, 190))
    fall_ = sum(np.sin(np.cumsum(TAU * f * r / SR)) / (1 + i) for i, r in enumerate((1, 1.02, 1.5, 2.01)))
    return soft(sweep_bp(noise(n, 781), curve(t, (0, 3800), (n, 700)), .7) * 2.2 * (t / n) ** 1.7 + fall_ * .35 * (t / n) ** 1.4 + lp(noise(n, 782), 160) * 4 * (t / n) ** 2, 1.4)


def impact():
    """And it goes out from there over all of them: warm, and it is morning (P5_THRONE dawn)."""
    n = 9.0
    t = tt(n)
    boom = mix(2.0 * drum(31, 2.6, 1.3, 791), 1.0 * drum(62, 1.4, 1.2, 792), hit(1.0, 4, 793, 120, 6200) * 1.3)
    sky = choir([146.8, 220, 293.7, 370, 440, 587.3], 7.0, 'ah', 3, .25, 794) * curve(tt(7.0), (0, 0), (.3, 1), (2.6, .8), (7.0, 0))
    wash = sweep_bp(noise(n, 795), curve(t, (0, 500), (1.6, 2600), (n, 900)), .7) * curve(t, (0, 0), (.25, 1), (3.4, .45), (n, 0))
    chime = mix(*(at(bell(f, 3.2, 796 + i, .5), .25 + .16 * i, .16) for i, f in enumerate((587.3, 740, 880, 1174.7, 1480))))
    return reverb(mix(soft(boom, 1.5) * 1.1, sky * .75, wash * .9, chime), sec=3.4, wet=.4, pre=.04, dark=5200, seed=791)


MADE = {'blow': blow, 'ringing': ringing, 'land': land, 'breath': breath, 'drag': drag, 'fall': fall, 'drum': one_drum, 'warm': warm, 'key': key, 'give': give, 'lift': lift, 'lurch': lurch, 'wind': wind, 'cold': cold,
        'step': step, 'sit': sit, 'still': still, 'turn': turn, 'ring': ring, 'eclipse': eclipse, 'morning': morning, 'asleep': asleep, 'name': name, 'names': names, 'hats': hats, 'bloom': bloom, 'away': away,
        'paper': paper, 'horn': horn, 'wet': wet, 'sniff': sniff, 'under': under, 'storm': storm, 'weep': weep, 'laugh': laugh,
        'inside': inside, 'quake': quake, 'panic': panic, 'ascent': ascent, 'pulse': pulse, 'dive': dive, 'impact': impact}
FAR = {'blow', 'lurch', 'wind', 'ring', 'eclipse', 'turn', 'name', 'names', 'hats', 'morning', 'still', 'drum', 'away', 'horn', 'storm', 'weep', 'laugh', 'under', 'inside', 'quake', 'panic', 'ascent', 'pulse', 'dive', 'impact', 'cold', 'breath'}


def one(n):
    write_ogg(os.path.join(ASSETS, 'sounds/end/%s.ogg' % n), fade(np.nan_to_num(MADE[n]()), .001, .03), 0.9)
    return n


def main():
    import multiprocessing as mp
    want = [n for n in MADE if n in sys.argv[1:] or len(sys.argv) < 2]
    os.makedirs(os.path.join(ASSETS, 'sounds/end'), exist_ok=True)
    with mp.get_context('fork').Pool(5) as pool:
        for n in pool.imap_unordered(one, want):
            print(n, end=' ', flush=True)
    s = read_sounds()
    for n in MADE:
        s['end.' + n] = {'category': 'neutral', 'sounds': [{'name': 'papon:end/' + n, 'attenuation_distance': 128 if n in FAR else 64}]}
    write_sounds(s)
    print(len(want), 'sounds')


if __name__ == '__main__':
    main()
