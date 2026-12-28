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


SRC = os.path.join(ROOT, 'tools/src/end')          # recordings: Helvar's army's drum (Groid World: host/boom1); noses (More Critters' gravedigger, Alex's Mobs' murmur)
CROWD = os.path.join(ROOT, 'tools/src/crowd')       # a real stadium (gitignored)


def clip(path, a=0.0, d=None):
    import librosa
    y, _ = librosa.load(path, sr=SR, mono=True, offset=a, duration=d)
    return y / (np.abs(y).max() + 1e-9)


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
    """What he sees is on this: the drum of Helvar's army, as it is in Groid World (the user: "just take that sound file and use it"), cut to one beat of it (then: "splice it up by two
    drum beats": DeathCues, one every 18 ticks, two to a picture)."""
    y = clip(os.path.join(SRC, 'helvar_drum.ogg'), 0, 1.25)
    return y * curve(tt(1.3)[:len(y)], (0, 1), (.62, 1), (1.0, .28), (1.25, 0))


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


def tear():
    """The sky, from one side of it to the other: a crack, the whole weight of it after, and everybody in the house at once (P5_LOOSE day, to dark)."""
    n = 4.6
    t = tt(n)
    rip = sweep_bp(noise(n, 1211), curve(t, (0, 7200), (.5, 2600), (1.5, 700), (n, 300)), .7) * (.35 + .65 * (np.abs(lp(noise(n, 1212), 38)) * 9).clip(0, 1)) * curve(t, (0, 1), (.7, .8), (1.9, .25), (n, 0)) * 2.4
    boom = mix(2.2 * drum(31, 2.8, 1.5, 1213), hit(1.0, 5, 1214, 90, 7000) * 1.8, at(braam([36.7, 55, 77.8, 110, 155.6], 3.2, (300, 5600, 260), 1215) * 1.5, .06))
    return reverb(soft(mix(rip, boom, at(gasp(2.4), .22, .75), at(crackle(int(2.4 * SR), 34, .7, 1216, 500), .3), at(bp(noise(3, 1217), 110, 900) * np.exp(-tt(3) * 1.1) * 1.6, .02)), 2.8), sec=3.2, wet=.3, pre=.02, dark=4200, seed=1211)


def gasp(n):
    """The first of that scream ({@link panic}), and it catches."""
    y = clip(os.path.join(ASSETS, 'sounds/end/panic.ogg'), .25, n)
    return y * curve(tt(n)[:len(y)], (0, 0), (.12, 1), (.9, .8), (n, 0))


def shut():
    """And it goes out: lower, and the wind that comes in after it (P5_LOOSE dark)."""
    n = 4.0
    t = tt(n)
    boom = mix(2.4 * drum(27, 2.8, 1.2, 1221), hit(.8, 6, 1222, 70, 3200) * 1.6, at(braam([32.7, 49, 69.3, 98], 2.8, (260, 3000, 180), 1223) * 1.4, .03))
    gust = sweep_bp(noise(n, 1224), curve(t, (0, 260), (.8, 900), (2.0, 520), (n, 380)), .25) * curve(t, (0, 0), (.5, 1), (2.2, .5), (n, 0)) * 2.2
    return reverb(soft(mix(boom, gust, at(bp(noise(3, 1225), 80, 600) * np.exp(-tt(3) * 1.2) * 1.5, .02)), 2.6), sec=3.2, wet=.3, pre=.02, dark=3000, seed=1221)


def omen():
    """Under what he says about it: it is on its way, and it does not get in front of his voice; then all of it is drawn in, and there is a hole where it was (P5_LOOSE dark + 16, to quake)."""
    n = beat('quake') - beat('dark') - .8
    t = tt(n)
    low = lp(noise(n, 1231), 85) * 4.5 * curve(t, (0, 0), (1.2, .35), (n - 1.4, .75), (n, 1))
    beatn = np.zeros(len(t))
    q = 1.2
    while q < n - 1.2:                                              # (sooner and sooner)
        v = drum(41, .9, .5, int(q * 90)) * (.3 + .6 * q / n)
        i = int(q * SR)
        beatn[i:i + len(v)] += v[:max(0, len(t) - i)]
        q += max(.22, .8 * (1 - q / n) + .16)
    rise = sweep_bp(noise(n, 1232), curve(t, (0, 200), (n - 1.5, 260), (n, 4600)), .6) * curve(t, (0, 0), (n - 1.5, .02), (n - .12, 1), (n, 0)) ** 1.6 * 3.4
    return fade(soft(low + beatn, 1.2) * .45 + rise, .3, .06)


def breaks():
    """All of it, at once (P5_LOOSE quake)."""
    n = 5.4
    boom = mix(2.6 * drum(29, 3.4, 1.7, 1241), hit(1.2, 4, 1242, 60, 7600) * 2.2, at(braam([36.7, 55, 73.4, 77.8, 110, 116.5], 4.2, (400, 6400, 240), 1243) * 1.7, .04), at(2.0 * drum(36, 2.4, 1.4, 1244), .55), at(rock(4.6, 1245, 110, 60, 4200), .1, 1.0))
    return reverb(soft(mix(boom, at(gasp(3.6), .4, .7)), 1.9), sec=3.0, wet=.28, pre=.02, dark=4200, seed=1241)[:int(n * SR)]


def bolt():
    """Lightning, onto the top of the house."""
    n = 3.0
    t = tt(n)
    snap = hit(.35, 16, 1251, 900, 11000) * 2.4
    roll = lp(noise(n, 1252), 240) * (.4 + 4 * np.abs(lp(noise(n, 1253), 7)) * 6).clip(0, 2) * curve(t, (0, 0), (.06, 1), (.8, .5), (n, 0)) * 2.4
    return reverb(soft(mix(snap, 1.4 * drum(46, 1.4, 1, 1254), roll, crackle(int(.5 * SR), 90, .7, 1255, 1400)), 1.6), sec=2.4, wet=.26, pre=.02, dark=4600, seed=1251)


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
    """Round, and faster, until it is one note, and it does not stop there: a storm in a well, with two of them in it (P5_THRONE rise, to stop)."""
    n = beat('stop') - beat('rise') + .1
    t = tt(n)
    k = t / n
    rate = 1.1 + 15 * k ** 2.2
    ph = np.cumsum(rate) / SR
    f = 110 * 2 ** (2.6 * k ** 1.5)
    tone = sum(np.sin(np.cumsum(TAU * f * r / SR)) * g for r, g in ((1, 1), (1.5, .5), (2, .5), (3, .25), (4, .16)))
    beatv = .5 + .5 * np.sin(TAU * ph)
    whirl = sweep_bp(noise(n, 221), np.clip(f * 6, 300, 6000), .45) * (.25 + .75 * beatv ** 2)
    air = sweep_bp(noise(n, 222), 420 + 900 * k + 200 * np.sin(TAU * .9 * t), .25) * 1.6
    y = whirl * 2.0 * (.35 + .65 * k) + tone * (.4 + .6 * np.roll(beatv, 4000)) * (.12 + .55 * k ** 1.5) + air * (.3 + .7 * k) + lp(noise(n, 223), 110) * 3.2 * (.4 + .6 * k)
    top = choir([146.8, 220, 293.7, 440, 587.3], n, 'ah', 3, n * .7, 224)[:len(t)]
    y = y + top * curve(t, (0, 0), (n * .3, .15), (n * .9, 1.2), (n, 1.2))
    r, q = rng_of(225), beat('tight') - beat('rise')
    y = y * curve(t, (0, 0), (.5, .8), (n - .12, 1), (n, 0))
    while q < n - .8:                                                     # and it strikes
        crack = mix(hit(.5, 9, int(q * 91), 700, 11000) * 1.5, at(crackle(int(.5 * SR), 160, .9, int(q * 53), 1800) * np.linspace(1, 0, int(.5 * SR)), .01), at(1.4 * drum(40, 1.4, 1, int(q * 37)), .05))
        a = int(q * SR)
        y[a:a + len(crack)] += crack[:max(0, len(y) - a)] * r.uniform(.6, 1.1)
        q += r.uniform(.45, 1.0) * (1.4 - .7 * q / n)
    return reverb(soft(y, 1.6), sec=2.0, wet=.24, pre=.02, dark=6000, seed=221)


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
    """The takes of his name in pieces, a "Pa-PON" each: (take, seconds from its beginning to the PON, the sound). (There is a hush before the second P: split at the quiet, they said "pon, pon".)"""
    out = []
    for k in range(6):
        if not os.path.exists(os.path.join(TAKES, '%s_%d.wav' % (name, k))):
            continue
        y, m = load('%s_%d' % (name, k)), int(.02 * SR)
        r = np.array([np.sqrt((y[a:a + m] ** 2).mean()) for a in range(0, len(y) - m, m)])
        on = np.concatenate([[0], (r > .10 * r.max()).astype(int), [0]])
        isle = list(zip(np.where(np.diff(on) > 0)[0], np.where(np.diff(on) < 0)[0]))
        for (a, b), (c, d) in zip(isle, isle[1:]):
            if .06 <= (b - a) * .02 <= .24 and (c - b) * .02 <= .12 and .16 <= (d - c) * .02 <= .7:
                e = min(len(y), (d + 5) * m)
                out.append((k, (c - a + 1) * .02, fade(y[max(0, (a - 1) * m):e], .005, .08)))
    return out


BEAT = 60 / 95.7                              # his last song's
NAMES = 25.2                                  # about where in it all of them come in (DeathCues: end.all)


def name():
    """One small voice, up in the stands, on its own: twice, a call of theirs apart (DeathScene.CHANT)."""
    p = sorted(said('p5_name'), key=lambda q: -len(q[2]))[:2]
    y = mix(*(at(fade(tuned(q[2], 3), .01, .08), i * 1.8, .85 + .15 * i) for i, q in enumerate(p)))
    return reverb(hp(y, 180), sec=2.2, wet=.2, pre=.07, dark=4800, seed=371)


def few():
    """The ones about him: up, one after another, and it is his name again, twice, not quite together."""
    r = rng_of(376)
    p = said('p5_name') + said('p5_chant')
    parts = []
    for c in range(2):
        for i in range(5 + 3 * c):
            _, a, y = p[(i * 3 + c) % len(p)]
            parts.append(at(fade(tuned(y, (-1.5, 1, 0, 2.4, -.7, 1.7, -2.2, .5)[i]), .01, .08), max(0, .30 + c * 1.8 - a + abs(r.normal(0, .035))), r.uniform(.6, 1)))
    return reverb(hp(mix(*parts), 170), sec=2.2, wet=.18, pre=.06, dark=5000, seed=376)


def names():
    """And then all of them, a call every 1.8 s (DeathScene.CHANT): a row, a stand, the house, and it is one voice, "Pa-PON", with a stadium under it; till his arm goes up (end.lifts)."""
    r = rng_of(381)
    import librosa
    # (together on the PON; slower than one man says it; every man at his own pitch: moved up and down, nobody hears "Papon" in it any more, tools/voice_tags.py and Whisper)
    voices = [(a / .85, librosa.effects.time_stretch(y, rate=.85)) for _, a, y in said('p5_chant') + said('p5_name')]
    calls = int((beat('lifts') - beat('all') + .9) / 1.8) + 1
    out, house = np.zeros(int((calls * 1.8 + 3) * SR)), np.zeros(int((calls * 1.8 + 3) * SR))
    for c in range(calls):
        k = min(1, .5 + .25 * c)
        if c == calls - 1:                                                 # (they see it: half of them have it out already)
            k = .5
        for i in range(int(8 + 22 * k)):
            first, v = voices[int(r.integers(len(voices)))]
            a = int((c * 1.8 + .36 - first + (0 if i < 6 else abs(r.normal(0, .014)))) * SR)
            out[a:a + len(v)] += v[:max(0, len(out) - a)] * (1 if i < 6 else r.uniform(.4, 1)) * (.4 + .6 * k)
        a = int((c * 1.8 + .36) * SR)
        e = curve(tt(1.5), (0, 0), (.3, 1), (.75, .8), (1.5, 0)) * k
        house[a:a + len(e)] += e
    roar = clip(os.path.join(CROWD, 'cheering.mp3'), 20, len(out) / SR + .1)[:len(out)]
    y = out / (np.abs(out).max() + 1e-9) * 1.6 + hp(lp(roar, 4000), 250) * (.12 + .10 * house)
    return reverb(soft(hp(lp(y, 9000), 140), 1.2), sec=1.9, wet=.1, pre=.05, dark=5200, seed=381)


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
    """Up through his nose, wet: twice, quick; and one more, longer, that shakes."""
    one = lambda k, f, a, b: fade(hp(tuned(clip(os.path.join(SRC, 'sniff_%s.ogg' % k)), f), 320)[int(a * SR):int(b * SR)], .004, .05)
    return reverb(mix(one('a', 1.5, .17, .42), at(one('b', 2.5, .20, .42), .33, .95), at(one('d', 1.5, .02, .46), .80, .85)), sec=.7, wet=.08, pre=.01, dark=5200, seed=541)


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


def rock(n, seed, k, low=60, high=3200):
    """Stone, coming down for {n} seconds, less and less of it."""
    def piece(q, i):
        d = q.uniform(.12, .5)
        return mix(hit(d, 16 / d * .3, seed + i, low * 2, high), .8 * drum(q.uniform(60, 140), d, .5, seed + 300 + i))
    r, y = rng_of(seed), np.zeros(int(n * SR))
    for i in range(k):
        v = piece(r, i)
        a = int(n * .85 * r.uniform(0, 1) ** 1.8 * SR)
        y[a:a + len(v)] += v[:max(0, len(y) - a)] * r.uniform(.2, 1)
    return y


def smash():
    """Head first through a stone floor, and all of it after."""
    n = 4.2
    t = tt(n)
    body = lp(noise(n, 851), 170) * (.6 + .4 * np.sin(TAU * 7 * t)) * curve(t, (0, 0), (.1, 1), (2.6, .7), (n, 0)) * 4
    return reverb(soft(mix(2.2 * drum(33, 2.2, 1.6, 852), hit(1.0, 5, 853, 90, 5200) * 2.0, at(rock(n - .1, 854, 60), .08, .9), body), 1.8), sec=2.6, wet=.26, pre=.02, dark=3400, seed=851)


def burst():
    """And out of it again, somewhere else."""
    n = 4.4
    t = tt(n)
    before = lp(noise(n, 861), 200) * curve(t, (0, 0), (.22, 1), (.3, 0), (n, 0)) * 3
    up = sweep_bp(noise(n, 862), curve(t, (0, 300), (.25, 300), (1.4, 1900), (n, 700)), .5) * curve(t, (0, 0), (.24, 0), (.32, 1), (2.0, .4), (n, 0)) * 1.8
    return reverb(soft(mix(before, up, at(mix(2.0 * drum(38, 2, 1.6, 863), hit(.9, 5, 864, 120, 6200) * 2.0, rock(3.8, 865, 80)), .02)), 1.8), sec=2.6, wet=.26, pre=.02, dark=3800, seed=861)


def rake():
    """Along the top of the stands: a wall, giving, for as long as there is any of it."""
    n = 4.8
    t = tt(n)
    e = curve(t, (0, 0), (.12, 1), (2.4, .8), (n, 0))
    grind = bp(noise(n, 871), 90, 620) * (.4 + .6 * np.clip(np.sin(TAU * 9 * t + 3 * np.sin(TAU * 1.3 * t)), 0, 1)) * 2.6 * e
    return reverb(soft(mix(1.6 * drum(44, 1.8, 1.3, 872), grind, at(rock(n - .1, 873, 95, 80, 4200), .05, 1.0), crackle(len(t), 40, .8, 874, 900) * e), 1.7), sec=2.8, wet=.28, pre=.03, dark=3800, seed=871)


def crumble():
    """A length of the wall with nothing under it: it cracks, it leans, and all of it is on the sand."""
    n = 4.6
    t = tt(n)
    e = curve(t, (0, 0), (.25, .35), (.9, 1), (2.2, .55), (n, 0))
    low = lp(noise(n, 881), 150) * e * 4
    return reverb(soft(mix(hit(.7, 5, 882, 140, 5200) * 1.2, low, at(1.8 * drum(36, 2.2, 1.6, 883), .75), at(rock(n - .3, 884, 110, 70, 3600), .2, 1.0), at(rock(n - 1.1, 885, 70, 60, 2600), .9, 1.0)), 1.7), sec=2.8, wet=.28, pre=.03, dark=3400, seed=881)


def glide():
    """Down out of a morning, and there is nothing wrong with them: two long bodies in the air, one after the other, and what each of them says."""
    n = 4.6
    t = tt(n)
    def one(a, f, seed):
        d = 3.2
        q = tt(d)
        air = sweep_bp(noise(d, seed), curve(q, (0, 420), (1.3, 1050), (d, 330)), .4) * np.sin(np.pi * q / d) ** 1.6 * 2.4
        low = lp(sum(np.sin(TAU * f * k * q + 1.2 * np.sin(TAU * f * .5 * q)) / k for k in range(1, 7)), 520) * (.7 + .3 * np.sin(TAU * 13 * q)) * curve(q, (0, 0), (.9, 0), (1.5, 1), (2.4, .7), (d, 0))
        return at(mix(air, low * .75), a)
    return reverb(mix(one(0, 52, 881), one(1.2, 44, 885)), sec=2.8, wet=.36, pre=.05, dark=3600, seed=881)


def coil():
    """Scales over gold, round and round and down; a head laid down on it, and the other one."""
    n = 3.6
    t = tt(n)
    e = curve(t, (0, 0), (.3, .8), (1.6, 1), (2.6, .5), (n, 0))
    scales = (crackle(len(t), 120, .8, 891, 1500) + bp(noise(n, 892), 700, 3600) * (.35 + .65 * np.sin(TAU * 2.6 * t) ** 2) * .7) * e
    tick = mix(*(at(metal(.5, ((840 + 60 * i, .5), (1510, .4), (2700, .25)), 893 + i, 6), .35 + .38 * i, .22) for i in range(6)))
    return reverb(mix(scales, tick, at(1.2 * drum(70, .7, .6, 899), 2.4), at(1.0 * drum(62, .7, .6, 900), 2.85)), sec=2.0, wet=.26, pre=.03, dark=4200, seed=891)


def murmur():
    """Everybody there, back: they breathe, and look at their hands, and talk, low (P5_THRONE himback - 14, till the band has the song: the user: "keep the stadium murmur until the song starts to play")."""
    n = beat('throne_end') - beat('himback') + .7 + beat('song') + 1.0
    y = clip(os.path.join(CROWD, 'ambience5.mp3'), 40)
    while len(y) < n * SR:                                                 # (as long as that takes: into itself, over three seconds)
        z, m = clip(os.path.join(CROWD, 'ambience5.mp3'), 40), 3 * SR
        k = np.linspace(0, 1, m)
        y = np.concatenate([y[:-m], y[-m:] * np.cos(k * np.pi / 2) + z[:m] * np.sin(k * np.pi / 2), z[m:]])
    y = y[:int(n * SR)]
    t = tt(n)[:len(y)]
    # (a stadium with nothing going on: what stands out of it taken down)
    env = lp(np.abs(y), 1.2) + 1e-4
    y = y * np.clip(np.median(env) / env, .3, 1.6)
    return lp(hp(y, 130), 3400) * curve(t, (0, 0), (3.0, 1), (n - 5, .85), (n - .8, 0), (n, 0))


def cries(who, seed):
    """One of the band, crying into his hands: what he can still say, and the air he has to get for it."""
    r = rng_of(seed)
    out, a = np.zeros(int(9 * SR)), r.uniform(0, .5)
    noses = [clip(os.path.join(SRC, 'sniff_%s.ogg' % k)) for k in 'abcd']
    lines = [load(q) for q in who]
    pitch = r.uniform(-2.5, 2.5)
    while a < 6.4:
        y = lines[int(r.integers(len(lines)))]
        y = tuned(trimmed(y), pitch)
        y = y * (.6 + .4 * np.sin(TAU * r.uniform(4, 5.5) * tt(len(y) / SR + .01)[:len(y)]))
        y = lp(y, 3800)                                                    # (his hands)
        i = int(a * SR)
        out[i:i + len(y)] += y[:max(0, len(out) - i)]
        a += len(y) / SR + .05
        y = fade(lp(hp(tuned(noses[int(r.integers(4))], r.uniform(0, 3)), 260), 3000)[:int(.7 * SR)], .004, .06) * .32
        i = int(a * SR)
        out[i:i + len(y)] += y[:max(0, len(out) - i)]
        a += len(y) / SR + r.uniform(.05, .5)
    return out


def sob():
    """His maestro, once, before he can stop it."""
    noses = clip(os.path.join(SRC, 'sniff_c.ogg'))
    y = load('p5_cry_a_2')
    q = tt(len(y) / SR)[:len(y)]
    return reverb(mix(fade(tuned(noses, 2), .004, .06) * .7, at(y * (.6 + .4 * np.sin(TAU * 5 * q)), .55)), sec=.8, wet=.1, pre=.01, dark=5000, seed=901)


def sobs():
    """The twelve of them, out loud (P5_FAREWELL stands_up - 6; under what he has to say to them, and done with as their hats come off)."""
    n = beat('bandhats') - beat('stands_up') + 1.6
    t = tt(n)
    sets = (['p5_cry_a_2', 'p5_cry_a_5'], ['p5_cry_b_7', 'p5_cry_b_9'], ['p5_cry_c_9', 'p5_cry_c_12'], ['p5_cry_a_14', 'p5_cry_a_6'], ['p5_cry_b_15', 'p5_cry_a_15'], ['p5_cry_c_15', 'p5_cry_a_3'])
    y = np.zeros(len(t))
    for i, w in enumerate(sets):
        v = np.concatenate([cries(w, 911 + i), cries(w, 931 + i)])[:len(t)]
        y[:len(v)] += v * (1 - .08 * i)
    quiet = beat('men') - beat('stands_up') + .3
    return reverb(y * curve(t, (0, .2), (.4, 1), (quiet, 1), (quiet + 1.2, .5), (n - 2.2, .32), (n, 0)), sec=1.6, wet=.2, pre=.03, dark=4600, seed=911)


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


def throng(pool, n, k, seed, shifts, when):
    """{k} of those takes at once, each somebody else's voice."""
    r = rng_of(seed)
    voices = [tuned(pool[i % len(pool)], q) for i, q in enumerate(shifts)]
    out = np.zeros(int(n * SR))
    for i in range(k):
        v = voices[int(r.integers(len(voices)))]
        a = int(when(r, i) * SR)
        out[a:a + len(v)] += v[:max(0, len(out) - a)] * r.uniform(.25, 1)
    return out / (np.abs(out).max() + 1e-9)


def panic():
    """A whole house, screaming: his band's own screams (scene 6's takes), a hundred times over, and a stadium on its feet under them."""
    n = 7.0
    pool = [trimmed(load('%s_%d' % (q, k))) for q in ('fear_a', 'fear_b', 'fear_d', 'fear_e', 'torn_a', 'torn_b', 'torn_c') for k in range(3) if os.path.exists(os.path.join(TAKES, '%s_%d.wav' % (q, k)))]
    y = throng(pool, n, 120, 721, [-3, 2, 5, 0, 7, 3, -1, 6, 4, 8, 1, 9, -2, 5, 3, 7], lambda r, i: r.uniform(0, 1) ** 1.4 * 5.2)
    crowd = tuned(clip(os.path.join(CROWD, 'cheering.mp3'), 30, n + .1), 3)[:int(n * SR)]
    return reverb(soft(hp(y, 180) * 1.5 + hp(crowd, 300) * .55, 1.4) * curve(tt(n), (0, .15), (.35, 1), (4.6, .8), (n, 0)), sec=2.4, wet=.3, pre=.05, dark=5000, seed=721)


def trimmed(y):
    import librosa
    return librosa.effects.trim(y, top_db=32)[0]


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
        v = one_drum() * (.9 + 1.0 * k)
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


MADE = {'tear': tear, 'shut': shut, 'omen': omen, 'breaks': breaks, 'bolt': bolt, 'blow': blow, 'ringing': ringing, 'land': land, 'breath': breath, 'drag': drag, 'fall': fall, 'drum': one_drum, 'warm': warm, 'key': key, 'give': give, 'lift': lift, 'lurch': lurch, 'wind': wind, 'cold': cold,
        'step': step, 'sit': sit, 'still': still, 'turn': turn, 'ring': ring, 'eclipse': eclipse, 'morning': morning, 'asleep': asleep, 'name': name, 'few': few, 'names': names, 'hats': hats, 'bloom': bloom, 'away': away,
        'paper': paper, 'horn': horn, 'wet': wet, 'sniff': sniff, 'under': under, 'storm': storm, 'weep': weep, 'laugh': laugh,
        'inside': inside, 'quake': quake, 'panic': panic, 'ascent': ascent, 'pulse': pulse, 'dive': dive, 'impact': impact,
        'smash': smash, 'burst': burst, 'rake': rake, 'crumble': crumble, 'glide': glide, 'coil': coil, 'murmur': murmur, 'sob': sob, 'sobs': sobs}
FAR = {'tear', 'shut', 'omen', 'breaks', 'bolt', 'blow', 'lurch', 'wind', 'ring', 'eclipse', 'turn', 'name', 'few', 'names', 'hats', 'morning', 'still', 'drum', 'away', 'horn', 'storm', 'weep', 'laugh', 'under', 'inside', 'quake', 'panic', 'ascent', 'pulse', 'dive', 'impact', 'cold', 'breath', 'smash', 'burst', 'rake', 'glide', 'coil', 'murmur', 'sobs'}


# how loud the loudest 0.4 s of each is (dB; his song is at -9 in the clip): the end of the world is not a rumble in the next room
LOUD = {'tear': -2, 'shut': -3, 'omen': -13, 'breaks': -2.5, 'bolt': -8, 'names': -6, 'name': -12, 'few': -9, 'drum': -6, 'ring': -6, 'impact': -5, 'pulse': -5, 'smash': -6, 'burst': -6, 'rake': -7, 'crumble': -7, 'quake': -6, 'dive': -7, 'panic': -8, 'sobs': -10, 'ascent': -8, 'glide': -10, 'coil': -11, 'sniff': -11, 'sob': -10}


def loud(y, db):
    """Up to that, and what goes over the top of it bent back, not cut."""
    m = int(.4 * SR)
    for _ in range(4):
        z = np.concatenate([[0], np.cumsum(y * y)])
        top = np.sqrt(((z[m:] - z[:-m]) / m).max()) if len(y) > m else np.sqrt((y * y).mean())
        y = y * 10 ** (db / 20) / (top + 1e-9)
        y = np.where(np.abs(y) > .6, np.sign(y) * (.6 + .36 * np.tanh((np.abs(y) - .6) / .36)), y)
    return y


def one(n):
    y = np.nan_to_num(MADE[n]())
    write_ogg(os.path.join(ASSETS, 'sounds/end/%s.ogg' % n), fade(loud(y, LOUD[n]) if n in LOUD else y, .001, .03), None if n in LOUD else 0.9)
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
