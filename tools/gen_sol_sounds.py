#!/usr/bin/env python3
"""Phase three's sounds (boss/Sol, boss/Jarana, 2026-12-26): his sun, his heels, his ring. Synthesized (tools/sfx.py), one to a thing you can see, dry enough to be heard through the band.

  python3.11 tools/gen_sol_sounds.py [--sheet out.png] [names]
"""
import os
import sys

import numpy as np

import sfx
from geo_util import read_sounds, write_sounds
from sfx import SR, TAU, bp, fade, hp, lp, mix, reverb, rng_of, soft, sweep_bp, sweep_lp, tt

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
ASSETS = os.path.join(ROOT, 'src/main/resources/assets/papon')


def noise(t, seed): return rng_of(seed).normal(0, 1, len(t))


def glide(t, f): return np.sin(np.cumsum(TAU * f / SR))


def thud(dur, f0, f1, decay, seed, click=.5):
    """Something heavy put down: a drop in pitch, the ground under it, the knock of the first touch."""
    t = tt(dur)
    body = glide(t, f1 + (f0 - f1) * np.exp(-t * 26)) * np.exp(-t * decay)
    earth = lp(noise(t, seed), 420) * np.exp(-t * decay * 1.3)
    knock = bp(noise(t, seed + 1), 900, 3600) * np.exp(-t * 90) * click
    return body * 1.2 + earth * 1.4 + knock


def fire(dur, lo, hi, seed, up=.03, down=5.0, rough=1.0):
    """Flame let go: noise opening and closing, its flutter, the crackle in it."""
    t = tt(dur)
    env = np.minimum(1, t / up) * np.exp(-t * down)
    air = sweep_bp(noise(t, seed), lo + (hi - lo) * np.exp(-((t - up * 1.5) / (dur * .22)) ** 2), .8)
    flutter = 1 + .45 * rough * lp(noise(t, seed + 1), 30) / .05 * .05
    return (air * flutter + lp(noise(t, seed + 2), 240) * .9 + sfx.crackle(len(t), 26, .5, seed + 3)) * env


def shimmer(dur, f, seed, rise=0.0):
    """The hum of light: close partials beating, never a struck bell."""
    t, r = tt(dur), rng_of(seed)
    y = sum(glide(t, f * k * (1 + rise * t / dur) * (1 + .002 * np.sin(TAU * r.uniform(4, 7) * t))) / k ** .8 for k in (1, 1.007, 1.5, 1.507, 2.01, 3.02))
    return y / 3


def machete_light():
    t = tt(.75)
    y = fire(.75, 300, 3800, 1, .12, 4.2) + shimmer(.75, 196, 2, .5) * np.minimum(1, t / .16) * np.exp(-t * 3) * .5
    return fade(soft(y, 2, .85), .01, .2)


def machete_cut():
    t = tt(.55)
    bell = np.exp(-((t - .10) / .07) ** 2)
    edge = sweep_bp(noise(t, 4), 900 + 5200 * bell, .4) * bell * 1.6
    return fade(soft(edge + fire(.55, 400, 2600, 5, .08, 7) * 1.1 + shimmer(.55, 262, 6, -.4) * bell * .5, 2.2, .92), .002, .15)


def machete_down():
    n = tt(1.5)
    y = mix((thud(1.4, 150, 38, 4.2, 8, .9), 0), (fire(1.5, 260, 3000, 9, .02, 3), .01), (bp(noise(n, 10), 1400, 5200) * np.exp(-n * 16), 0))
    return fade(soft(reverb(y, 1.2, .16), 2.6, .97), 0, .5)


def heel():
    y = mix((thud(.62, 210, 58, 9, 12, 1.5), 0), (thud(.3, 340, 150, 26, 14, 1.2) * .5, .055), (fire(.5, 300, 1900, 15, .01, 9) * .6, .0))
    return fade(soft(y, 2.8, .95), 0, .15)


def sun_dash():
    t = tt(.6)
    bell = np.exp(-((t - .13) / .1) ** 2)
    return fade(soft(sweep_bp(noise(t, 20), 350 + 2600 * bell, .7) * bell * 1.8 + glide(t, 70 + 160 * bell) * bell * .7 + fire(.6, 300, 2200, 21, .05, 6), 2.2, .92), .004, .2)


def ropes():
    """The ropes of a ring: slack, tight, and let go."""
    t = tt(.7)
    f = 92 * (1 + .5 * np.exp(-t * 16))
    y = sum(glide(t, f * k * (1 + .012 * np.sin(TAU * 17 * t) * np.exp(-t * 4))) / k for k in (1, 2, 3, 4, 5)) * np.exp(-t * 6)
    creak = bp(noise(t, 24), 300, 900) * (.5 + .5 * np.sign(np.sin(np.cumsum(TAU * (40 + 60 * t) / SR)))) * np.exp(-((t - .06) / .05) ** 2)
    return fade(soft(y * .8 + creak + thud(.7, 120, 50, 10, 25, .5) * .7, 2, .9), .002, .2)


def ring_bell():
    """Ding ding ding: the bell of a lucha, struck by hand."""
    def one(amp):
        t, r = tt(1.1), rng_of(30)
        return amp * sum(g * np.sin(TAU * 1180 * k * t + r.uniform(0, 6)) * np.exp(-t * d) for k, g, d in ((1, 1, 4), (1.48, .6, 6), (2.36, .5, 9), (3.9, .3, 18))) * np.minimum(1, t / .001)
    return fade(soft(mix((one(.8), 0), (one(.75), .17), (one(1), .34)), 1.4, .7), 0, .4)


def elbow():
    t = tt(1.5)
    y = mix((thud(1.5, 170, 34, 3.6, 33, 1.2), 0), (thud(.7, 90, 44, 7, 35, .3) * .7, .09), (bp(noise(t, 36), 200, 1500) * np.exp(-t * 7), 0), (sfx.rattle(1.1, 26, 37, 500, 3200) * .5, .06))
    return fade(soft(reverb(y, 1.1, .15), 3, .97), 0, .5)


def whip_up():
    t = tt(1.25)
    k = np.minimum(1, t / 1.05)
    y = sweep_bp(noise(t, 40), 240 + 2400 * k ** 2, .5) * k + shimmer(1.25, 110, 41, 1.2) * k * .9 + glide(t, 46 + 40 * k) * k * .6
    return fade(soft(y * (1 + .4 * np.sin(np.cumsum(TAU * (6 + 16 * k) / SR))), 1.8, .8), .05, .06)


def whip_crack():
    t = tt(.7)
    crack = hp(noise(t, 44), 1500) * np.exp(-t * 70) * 2.4
    tail = sweep_bp(noise(t, 45), 700 + 3200 * np.exp(-t * 12), .6) * np.exp(-t * 7)
    return fade(soft(reverb(crack + tail + thud(.7, 190, 62, 13, 46, .3) * .8, .8, .14), 2.6, .97), 0, .2)


def whip_hum():
    t = tt(.72)
    bell = np.sin(np.pi * t / .72) ** 2
    return fade(soft((sweep_bp(noise(t, 48), 260 + 900 * bell, .6) * 1.2 + shimmer(.72, 98, 49) * .7 + glide(t, 62 + 22 * bell) * .5) * bell, 1.8, .75), .01, .03)


def stone_rise():
    """A stone the size of a bullring dragged up into the light."""
    t = tt(2.4)
    k = np.minimum(1, t / .5) * np.exp(-np.maximum(0, t - 1.5) * 4)
    grind = bp(noise(t, 50), 90, 700) * (.55 + .45 * np.sign(np.sin(np.cumsum(TAU * (17 + 9 * lp(noise(t, 51), 3) / .02 * .02) / SR)))) * k
    y = mix((grind * 1.8 + lp(noise(t, 52), 110) * k * 2.2, 0), (thud(.9, 120, 32, 5, 53, .8) * 1.3, 1.5), (sfx.rattle(1.6, 40, 55, 700, 3600) * .35, .2))
    return fade(soft(reverb(y, 1.6, .2), 2.4, .95), .05, .5)


def stone_call():
    """Stone locking home, and what is under it starting to burn."""
    t = tt(1.25)
    k = np.minimum(1, t / 1.2)
    y = mix((thud(.45, 240, 92, 14, 58, 1.6), 0), (thud(.4, 200, 80, 14, 59, 1.0) * .7, .11), ((sweep_bp(noise(t, 60), 200 + 1900 * k ** 2, .5) + shimmer(1.25, 82, 61, .9) * .8 + glide(t, 40 + 50 * k)) * k ** 1.5 * .8, 0))
    return fade(soft(y, 2, .88), 0, .03)


def stone_blast():
    t = tt(1.8)
    y = mix((thud(1.8, 130, 30, 3.4, 64, 1), 0), (fire(1.8, 220, 2600, 65, .03, 2.6) * 1.5, 0), (fire(1.2, 500, 4200, 66, .02, 5) * .6, .07), (sfx.rattle(1.3, 30, 67, 600, 3000) * .35, .15))
    return fade(soft(reverb(y, 1.4, .18), 2.8, .97), 0, .6)


def sun_gather():
    t = tt(1.1)
    k = np.minimum(1, t / 1.0)
    return fade(soft((sweep_bp(noise(t, 70), 500 + 1800 * k, .5) + shimmer(1.1, 165, 71, .8) * 1.0) * k ** 1.3 * (1 + .3 * np.sin(np.cumsum(TAU * (5 + 14 * k) / SR))), 1.8, .8), .04, .08)


def sun_throw(): return fade(soft(fire(.5, 380, 2600, 74, .05, 7) * 1.3 + shimmer(.5, 220, 75, -.5) * np.exp(-tt(.5) * 6) * .5, 2, .85), .004, .15)


def burst(seed):
    """One of them going off (Jarana's): there are many, so it is short, and low."""
    return fade(soft(thud(.6, 150, 56, 9, seed, .7) + fire(.6, 320, 2100, seed + 2, .015, 8) * 1.2, 2.2, .85), 0, .2)


def cactus():
    t = tt(.5)
    pop = glide(t, 90 + 260 * np.exp(-((t - .05) / .04) ** 2)) * np.exp(-t * 14)
    tear = bp(noise(t, 90), 700, 3400) * np.exp(-t * 18) * (.6 + .4 * np.sign(np.sin(TAU * 75 * t)))
    return fade(soft(pop + tear * 1.4 + thud(.5, 120, 60, 12, 91, .4) * .8, 2, .85), 0, .15)


def car_grab():
    y = mix((sfx.rattle(.5, 9, 95, 300, 2200), 0), (thud(.6, 160, 70, 9, 96, 1), .02), (bp(noise(tt(.8), 97), 180, 900) * np.exp(-tt(.8) * 4) * (.5 + .5 * np.sin(TAU * 21 * tt(.8))), .12))
    return fade(soft(y, 2.2, .9), 0, .2)


def car_slam():
    t = tt(1.7)
    glass = hp(sfx.rattle(1.2, 60, 100, 3000, 9000), 2200) * .55
    sheet = bp(noise(t, 101), 260, 2400) * np.exp(-t * 9) * (.7 + .3 * np.sin(TAU * 47 * t))
    y = mix((thud(1.7, 150, 32, 3.6, 102, 1.4), 0), (sheet * 1.7, 0), (glass, .03), (thud(.5, 110, 60, 10, 103, .8) * .6, .16), (sfx.rattle(.9, 16, 104, 250, 1500) * .7, .1))
    return fade(soft(reverb(y, 1.2, .15), 3, .98), 0, .5)


def comet_fall():
    t = tt(1.4)
    k = t / 1.4
    y = sweep_bp(noise(t, 110), 2400 - 1900 * k, .4) * (.25 + .75 * k ** 2) + glide(t, 520 * (1 - .72 * k)) * .35 * k + lp(noise(t, 111), 200) * k ** 2 * 1.6
    return fade(soft(y, 2, .9), .1, .02)


def sombrero_spin():
    t = tt(.6)
    bell = np.sin(np.pi * t / .6) ** 2
    return fade(soft(sweep_bp(noise(t, 115), 600 + 1500 * bell, .5) * bell * (.55 + .45 * np.sin(TAU * 19 * t)) * 1.8, 1.8, .8), .01, .05)


SOUNDS = {'machete_light': (machete_light, 64), 'machete_cut': (machete_cut, 64), 'machete_down': (machete_down, 96), 'heel': (heel, 80), 'sun_dash': (sun_dash, 80), 'ropes': (ropes, 80), 'ring_bell': (ring_bell, 96),
          'elbow': (elbow, 96), 'whip_up': (whip_up, 80), 'whip_crack': (whip_crack, 96), 'whip_hum': (whip_hum, 64), 'stone_rise': (stone_rise, 128), 'stone_call': (stone_call, 128), 'stone_blast': (stone_blast, 128),
          'sun_gather': (sun_gather, 80), 'sun_throw': (sun_throw, 80), 'burst': ([lambda: burst(80), lambda: burst(84), lambda: burst(88)], 48), 'cactus': (cactus, 48), 'car_grab': (car_grab, 80), 'car_slam': (car_slam, 128),
          'comet_fall': (comet_fall, 128), 'sombrero_spin': (sombrero_spin, 48)}


def main(argv):
    sheet = argv[argv.index('--sheet') + 1] if '--sheet' in argv else None
    want = [a for a in argv if a in SOUNDS] or list(SOUNDS)
    events, pics = read_sounds(), []
    for name in want:
        make, far = SOUNDS[name]
        files, many = [], make if isinstance(make, list) else [make]
        for i, m in enumerate(many):
            y, f = np.asarray(m()), f'sol_{name}' + (f'_{i}' if len(many) > 1 else '')
            sfx.write_ogg(os.path.join(ASSETS, 'sounds/boss', f + '.ogg'), y)
            files.append({'name': f'papon:boss/{f}', 'attenuation_distance': far})
            print(f'{f:18s} {len(y) / SR:.2f} s, peak {np.abs(y).max():.2f}, rms {20 * np.log10(sfx.rms(y) + 1e-9):.1f} dB')
            pics.append((f, y))
        events[f'boss.sol_{name}'] = {'sounds': files}
    write_sounds(events)
    if sheet:
        from PIL import Image
        ims = []
        for f, y in pics:
            p = f'{sheet}.{f}.png'
            sfx.spectrogram_png(sfx.pad(y, .05), p, 512, 128, 12000, f)
            ims.append(Image.open(p).convert('RGB').resize((220, 180)))
            os.remove(p)
        out = Image.new('RGB', (220 * 8, 180 * -(-len(ims) // 8)))
        for i, im in enumerate(ims): out.paste(im, (220 * (i % 8), 180 * (i // 8)))
        out.save(sheet)


if __name__ == '__main__':
    main(sys.argv[1:])
