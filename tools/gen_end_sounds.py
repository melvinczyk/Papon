"""Scene 7's own sounds (boss/DeathCues): the last blow, and a ringing where the world was; hands dragging a man over sand; a key; a sky nobody is holding; you, sat down, and
nothing at all; two seasons torn apart, a ring, an eclipse, a year in three seconds; a morning; his name, one small voice first and then every seat in the house (takes of
tools/gen_band_voice.py: p5_name, p5_chant), hats, an ember, flowers, and a piece of paper.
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


def nobody():
    """A full house, not saying anything: the air in it, a rope on a pole, one seat."""
    n = 4.2
    t = tt(n)
    air = lp(noise(n, 81), 420) * (1 + 6 * lp(noise(n, 82), .8)) * curve(t, (0, 0), (1, 1), (3, .9), (n, 0)) * .9
    rope = mix(*(at(metal(.5, ((1240, .5), (1893, .35), (2710, .2)), 83 + i, 7), s, g) for i, (s, g) in enumerate(((.5, .5), (.82, .25), (2.15, .4), (3.0, .2)))))
    return reverb(mix(air, rope * .35, at(hit(.12, 40, 88, 250, 1200), 1.6, .35)), sec=3.0, wet=.4, pre=.08, dark=2600, seed=81)


def key():
    """Steel on steel, and a little wooden potato."""
    y = mix(*(at(metal(.8, ((2210 + 90 * i, .7), (3180 - 40 * i, .6), (4870, .4), (6120 + 60 * i, .25)), 91 + i, 3.4), s, g) for i, (s, g) in enumerate(((0, 1), (.07, .55), (.16, .7), (.31, .35), (.47, .2)))))
    return reverb(mix(y, at(hit(.06, 70, 97, 500, 1800), .10, .8)), sec=1.0, wet=.16, pre=.01, dark=7000, seed=91)


def give():
    """Into your hand, and the hand shut on it."""
    return mix(hit(.14, 34, 101, 180, 1500) * 1.4, at(key(), .02, .5), at(drum(110, .3, .2, 102), .0, .6), at(hit(.3, 14, 103, 700, 3600), .10, .35))


def lift():
    """Cloth, and a weight."""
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


def flick():
    """A day; a night."""
    n = .62
    t = tt(n)
    return sweep_bp(noise(n, 131), curve(t, (0, 400), (.16, 3800), (n, 500)), .6) * curve(t, (0, 0), (.13, 1.3), (.24, .5), (n, 0)) + np.sin(np.cumsum(TAU * curve(t, (0, 90), (.18, 240), (n, 110)) / SR)) * curve(t, (0, 0), (.15, .5), (n, 0))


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


def split():
    """Down the middle of the world: a summer, a winter."""
    n = 4.6
    t = tt(n)
    tear = sweep_bp(noise(n, 201), curve(t, (0, 5600), (.5, 900), (n, 300)), .8) * np.exp(-t * 2.2) * 2.0
    noon = choir([293.7, 370, 440], n, 'ah', 3, .2, 202) * curve(t, (0, 0), (.3, 1), (2.6, .6), (n, 0)) * .6
    ice = mix(*(at(bell(f, 3.4, 205 + i, 1.4), .06 * i, .20) for i, f in enumerate((1174.7, 1396.9, 1760, 2217.5))))
    return reverb(mix(tear, 1.5 * drum(35, 2.0, 1.2, 203), noon, ice), sec=3.2, wet=.34, pre=.03, dark=6000, seed=201)


def cross():
    n = 2.4
    t = tt(n)
    a = sweep_bp(noise(n, 211), curve(t, (0, 500), (.42, 3600), (1.2, 420), (n, 200)), .6) * np.exp(-((t - .42) / .22) ** 2) * 2.2
    b = sweep_bp(noise(n, 212), curve(t, (0, 400), (.62, 2700), (1.4, 380), (n, 200)), .6) * np.exp(-((t - .62) / .24) ** 2) * 2.0
    return reverb(mix(a, b, at(bell(196, 3.0, 213, .9), .5, .5), at(drum(48, 1.0, .8, 214), .5)), sec=2.6, wet=.3, pre=.02, dark=5200, seed=211)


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


def year():
    """A winter, a spring, a summer and an autumn, one behind the other, over everybody."""
    n = 6.5
    t = tt(n)
    front = sum(sweep_bp(noise(n, 241 + i), curve(t, (0, 260), (.15 + s, c), (1.6 + s, c * .45), (n, 260)), .7) * np.exp(-np.clip(t - s - .15, 0, None) * 1.5) * (t > s) * np.clip((t - s) / .12, 0, 1) for i, (s, c) in enumerate(((0, 5200), (.24, 2600), (.48, 1700), (.72, 900))))
    sung = choir([146.8, 220, 293.7, 370, 440, 587.3], n, 'ah', 3, .25, 245) * curve(t, (0, 0), (.4, 1), (2.6, .7), (n, 0)) * .75
    glitter = mix(*(at(bell(f, 2.0, 250 + i, 1.3), .1 + .13 * i, .13) for i, f in enumerate((1174.7, 1480, 1760, 2349.3, 2960, 1760, 2349.3, 3520))))
    return reverb(mix(front * 1.7, braam([36.7, 73.4, 110, 146.8, 185], 4.8, (300, 3400, 600), 246) * .9, 1.6 * drum(33, 2.4, 1.2, 247), sung, glitter), sec=3.8, wet=.36, pre=.03, dark=6400, seed=241)


def faces():
    """Eight hundred skulls, surprised at what they are."""
    n = 2.8
    r = rng_of(261)
    t = tt(n)
    crowd = np.zeros(int(n * SR))
    for i in range(46):
        d = r.uniform(.28, .7)
        v = voice(r.uniform(140, 430), d, ('ah', 'oh')[i % 2], rise=.06, seed=270 + i, breath=.6, glide=lambda q: 1 + .22 * np.clip(q / .18, 0, 1)) * np.hanning(int(d * SR))
        s = int(r.uniform(0, 1.3) * SR)
        crowd[s:s + len(v)] += v[:len(crowd) - s]
    pops = mix(*(at(hit(.03, 130, 330 + i, 700, 4200), r.uniform(0, 1.4), r.uniform(.2, .6)) for i in range(60)))
    return reverb(mix(crowd * .22, pops * .35), sec=2.6, wet=.42, pre=.06, dark=4200, seed=261)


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
NAMES = 27.7                                  # about where in it all of them come in (DeathCues: end.all, -26)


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
    when = [beats[first + 4 * c] - beats[first] for c in range(9)]
    calls, out = len(when), np.zeros(int((when[-1] + 3) * SR))
    for c in range(calls):
        k = min(1, .10 + .22 * c)
        fallen = 1 if c < calls - 2 else (.7 if c == calls - 2 else .45)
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


def out():
    """An ember, let go."""
    n = 2.2
    t = tt(n)
    return mix(hp(noise(n, 401), 1800) * curve(t, (0, .1), (.15, .6), (.6, .2), (n, 0)), crackle(len(t), 22, .8, 402, 2200) * np.exp(-t * 2.2), np.sin(np.cumsum(TAU * curve(t, (0, 220), (1.6, 73)) / SR)) * curve(t, (0, .4), (.8, .25), (n, 0)))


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


MADE = {'blow': blow, 'ringing': ringing, 'land': land, 'breath': breath, 'drag': drag, 'fall': fall, 'drum': one_drum, 'warm': warm, 'nobody': nobody, 'key': key, 'give': give, 'lift': lift, 'lurch': lurch,
        'flick': flick, 'wind': wind, 'cold': cold, 'step': step, 'sit': sit, 'still': still, 'turn': turn, 'split': split, 'cross': cross, 'ring': ring, 'eclipse': eclipse, 'year': year, 'faces': faces,
        'morning': morning, 'asleep': asleep, 'name': name, 'names': names, 'hats': hats, 'out': out, 'bloom': bloom, 'away': away, 'paper': paper}
FAR = {'blow', 'lurch', 'wind', 'split', 'cross', 'ring', 'eclipse', 'year', 'faces', 'turn', 'name', 'names', 'hats', 'morning', 'still', 'drum', 'away', 'nobody'}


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
