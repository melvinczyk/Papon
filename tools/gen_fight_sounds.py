#!/usr/bin/env python3
"""The sounds of the fight on foot (2026-12-26): what warns you, and what his kitchen sounds like going past your ear. Synthesized (tools/sfx.py), short, dry, mastered so that a warning is heard over the music.

  boss/tell            a blow is coming that a step aside gets you out of: light off a clean edge
  boss/tell_heavy      one that goes through a shield, or that you had better not be near: the edge dragged, a growl under it
  boss/blade_0..2      his spatula and his cleavers through the air
  boss/blade_heavy_0..1  the same with all of him behind it
  boss/comal           the comal on the ground: a pan the size of a table
  boss/trompo_*        El Trompo: set down, its knife through the meat, hit, broken, a slab sent back, and that slab in his face
  boss/bell_*          ¡Orden lista!: the bell on his counter. High: your left. Low: your right. Twice, between the two: all round
  boss/salsa_*         two bottles squeezed; a colour coming to the boil; and up it goes

Writes the .ogg files and their sounds.json entries.   python3.11 tools/gen_fight_sounds.py [--sheet out.png] [names]
"""
import os
import sys

import numpy as np

import sfx
from geo_util import read_sounds, write_sounds
from sfx import SR, TAU, bp, fade, hp, lp, mix, reverb, rng_of, soft, sweep_bp, tt

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
ASSETS = os.path.join(ROOT, 'src/main/resources/assets/papon')


def ring(f, dur, modes, decay, seed=0):
    """Struck metal: {ratio: level}, the higher the shorter."""
    t, r = tt(dur), rng_of(seed)
    return sum(g * np.sin(TAU * f * k * t + r.uniform(0, TAU)) * np.exp(-t * decay * k ** 0.6) for k, g in modes.items()) * np.minimum(1, t / 0.0012)


def tell():
    t = tt(.34)
    y = ring(2350, .34, {1: 1, 1.503: .8, 2.02: .45, 2.71: .35}, 13, 1)
    slip = sweep_bp(rng_of(2).normal(0, 1, len(t)), 3000 + 7000 * np.minimum(1, t / .09), .3) * np.exp(-((t - .05) / .035) ** 2)
    return fade(soft(mix((y, 0), (slip * 1.6, 0)), 1.6, .72), 0, .16)


def tell_heavy():
    t, r = tt(.55), rng_of(5)
    edge = ring(880, .55, {1: 1, 1.41: .9, 1.98: .6, 2.63: .5, 3.4: .3}, 7, 6)
    drag = bp(r.normal(0, 1, len(t)), 900, 4200) * (0.55 + 0.45 * np.sign(np.sin(TAU * 58 * t))) * np.minimum(1, t / .02) * np.exp(-t * 8)
    ph = np.cumsum(TAU * (92 - 26 * t / .55) / SR)
    growl = lp(sfx.saw(ph) + .6 * sfx.saw(ph * 1.013), 700) * np.minimum(1, t / .03) * np.exp(-t * 6)
    return fade(soft(edge * .8 + drag * .9 + growl * 1.1, 2.4, .9), 0, .24)


def blade(seed, dur=.34, lo=700, hi=2600, body=.0):
    """Air torn by something flat: up as it comes, down as it goes by, the plate of it fluttering."""
    t, r = tt(dur), rng_of(seed)
    u = t / dur
    bell = np.exp(-((u - .42) / .2) ** 2)
    air = sweep_bp(r.normal(0, 1, len(t)), lo + (hi - lo) * bell, .45) * bell
    flutter = 1 + .5 * np.sin(TAU * (34 + 5 * seed) * t)
    hum = ring(410 + 37 * seed, dur, {1: .5, 2.31: .35, 3.9: .2}, 5, seed) * bell * .22
    deep = lp(r.normal(0, 1, len(t)), 260) * bell * body
    return fade(soft(air * flutter + hum + deep, 1.8, .8), .004, .05)


def comal():
    # (a plate: its modes crowd together as they go up, and beat; the hit itself is iron on earth)
    y = ring(168, 1.7, {1: .8, 1.59: 1, 2.14: .8, 2.30: .75, 2.92: .6, 3.6: .5, 4.06: .42, 5.4: .3, 7.1: .2}, 2.6, 9)
    t = tt(.5)
    thump = np.sin(np.cumsum(TAU * (52 + 60 * np.exp(-t * 30)) / SR)) * np.exp(-t * 11)
    slap = hp(rng_of(3).normal(0, 1, len(t)), 1200) * np.exp(-t * 45) * .6
    return soft(reverb(mix((y * .8, 0), (thump * 1.5, 0), (slap, 0)), .9, .16), 2.0, .92)


def knock(f, dur, drop=1.0, decay=11):
    """Something heavy on earth."""
    t = tt(dur)
    return np.sin(np.cumsum(TAU * f * (1 + drop * np.exp(-t * 30)) / SR)) * np.exp(-t * decay)


def wet(seed, dur, lo=300, hi=2400, decay=18):
    """Meat, or a ladle of something thick: a slap with no ring to it."""
    t, r = tt(dur), rng_of(seed)
    return bp(r.normal(0, 1, len(t)), lo, hi) * np.exp(-t * decay) * (.7 + .3 * np.sin(TAU * 46 * t + 6 * np.exp(-t * 20)))


def hiss(seed, dur, up=.03, decay=2.2):
    t, r = tt(dur), rng_of(seed)
    return hp(r.normal(0, 1, len(t)), 3800) * np.minimum(1, t / up) * np.exp(-t * decay) * (.75 + .25 * lp(r.normal(0, 1, len(t)), 24) * 6)


def trompo_slam():
    y = ring(122, 1.6, {1: .9, 1.63: 1, 2.2: .7, 2.87: .7, 3.9: .5, 5.1: .35, 6.6: .22}, 3.4, 31)
    legs = [(ring(640 + 90 * k, .3, {1: .5, 1.7: .4, 2.9: .3}, 22, 40 + k) * .5, .02 + .034 * k) for k in range(3)]
    return soft(reverb(mix((knock(46, .8, 1.3, 7) * 1.9, 0), (y * .6, .004), (wet(33, .5) * 1.1, .02), (hiss(34, 1.3) * .28, .1), *legs), .9, .14), 2.1, .95)


def trompo_cut():
    t = tt(.42)
    u = t / .42
    zip_ = sweep_bp(rng_of(35).normal(0, 1, len(t)), 5200 - 3800 * u, .28) * np.exp(-((u - .22) / .16) ** 2)
    edge = ring(1720, .42, {1: .5, 1.48: .5, 2.31: .35}, 15, 36)
    return fade(soft(mix((zip_ * 1.9, 0), (edge * .5, .01), (wet(37, .3, 500, 3200, 26) * .9, .07)), 1.8, .85), .002, .06)


def trompo_struck(k):
    return fade(soft(mix((wet(50 + k, .32, 260, 1900, 20) * 1.5, 0), (knock(88 + 9 * k, .25, .6, 20) * 1.1, 0), (ring(980 + 120 * k, .3, {1: .3, 1.62: .3, 2.7: .2}, 20, 53 + k) * .4, .006)), 1.8, .85), .001, .06)


def trompo_back():
    """The knife's edge met: clean, high, with a run up in it. You did that."""
    run = [(ring(f, .9, {1: 1, 1.5: .5, 2.01: .4, 3.02: .2}, 6.5, 60 + i) * g, .045 * i) for i, (f, g) in enumerate(((1318, .8), (1760, .8), (2637, 1)))]
    t = tt(.4)
    away = sweep_bp(rng_of(64).normal(0, 1, len(t)), 900 + 3600 * t / .4, .4) * np.exp(-((t - .16) / .09) ** 2)
    return fade(soft(reverb(mix((knock(120, .2, 1, 24) * 1.2, 0), (away * 1.3, .04), *run), .6, .16), 1.6, .9), 0, .2)


def trompo_hit():
    return soft(reverb(mix((knock(58, .6, 1.4, 9) * 1.8, 0), (wet(66, .5, 220, 1700, 11) * 1.8, 0), (ring(240, .7, {1: .4, 1.6: .5, 2.4: .4, 3.7: .25}, 9, 67) * .5, .01)), .6, .12), 2.0, .92)


def trompo_down():
    n = [(ring(300 + 210 * k, .5, {1: .8, 1.57: .7, 2.4: .5, 3.6: .3}, 9 + k, 70 + k) * (.9 - .12 * k), .05 + .09 * k) for k in range(4)]
    return soft(reverb(mix((knock(70, .5, 1.2, 9) * 1.5, 0), (wet(75, .7, 240, 2000, 8) * 1.6, 0), (hiss(76, 1.2) * .3, .1), *n), .7, .13), 2.0, .92)


def ding(f, dur=1.3, seed=80):
    """A counter bell: a steel cup and a striker the size of a pea. Its partials are a cup's, not a temple's."""
    y = ring(f, dur, {1: 1, 1.003: .7, 2.76: .45, 5.4: .22, 8.9: .08}, 3.6, seed)
    t = tt(.02)
    return mix((y, 0), (hp(rng_of(seed + 1).normal(0, 1, len(t)), 3000) * np.exp(-t * 300) * .6, 0))


def bell_high(): return fade(soft(reverb(ding(2349), .4, .08), 1.5, .85), 0, .3)


def bell_low(): return fade(soft(reverb(ding(1175, 1.4, 82), .4, .08), 1.7, .92), 0, .3)


def bell_twice(): return fade(soft(reverb(mix((ding(1661, .5, 84), 0), (ding(1661, 1.2, 85) * 1.1, .15)), .4, .08), 1.6, .9), 0, .3)


def salsa_spray():
    """Two bottles, held open for as long as he takes to go round (1.2 s): air and salsa by turns."""
    d = 1.35
    t, r = tt(d), rng_of(90)
    sputter = np.clip(.55 + .9 * lp(r.normal(0, 1, len(t)), 30) * 6, 0, 1.3)
    env = np.minimum(1, t / .05) * np.minimum(1, (d - t) / .16)
    round_ = .75 + .25 * np.sin(TAU * t / .62)
    y = bp(r.normal(0, 1, len(t)), 700, 3600) * sputter + .8 * bp(r.normal(0, 1, len(t)), 220, 800) * sputter ** 2
    return fade(soft(y * env * round_ * 2.2, 1.6, .8), .01, .1)


def salsa_boil():
    """Bubbles, more and bigger, up to when it goes (the longest call: 1.35 s)."""
    d, r = 1.5, rng_of(92)
    y = np.zeros(int(SR * (d + .2)))
    at = 0.0
    while at < d:
        u = at / d
        L = int(SR * r.uniform(.04, .09))
        k = np.arange(L) / SR
        f = r.uniform(150, 420) * (1 + .5 * u)
        i = int(at * SR)
        y[i:i + L] += np.sin(np.cumsum(TAU * f * (1 + 6 * k)) / SR) * np.sin(np.pi * k * SR / L) ** .6 * r.uniform(.5, 1) * (.35 + .65 * u)
        at += r.uniform(.5, 1.5) * (.05 - .032 * u)
    low = lp(r.normal(0, 1, len(y)), 130) * np.linspace(.2, 1, len(y)) * 2.4
    return fade(soft(mix((y, 0), (low, 0)), 1.9, .85), .02, .12)


def salsa_erupt():
    t, r = tt(1.0), rng_of(94)
    up = sweep_bp(r.normal(0, 1, len(t)), 380 + 2400 * np.exp(-((t - .1) / .13) ** 2), .55) * np.minimum(1, t / .012) * np.exp(-t * 4.2)
    rain = [(wet(100 + k, .12, 500, 3400, 40) * r.uniform(.25, .6), r.uniform(.4, .95)) for k in range(16)]
    return fade(soft(reverb(mix((knock(50, .7, 1.8, 8) * 1.9, 0), (up * 2.2, 0), (wet(95, .5, 200, 1500, 9) * 1.4, .01), *rain), .7, .12), 2.1, .95), 0, .2)


def shutter(up):
    """The truck's shutter: slats over a rail, quicker and quicker, and the bar on the counter; or hauled up, hand over hand, and home."""
    dur = 1.2 if up else .85
    n, r = int(SR * (dur + .9)), rng_of(21 + up)
    y, t = np.zeros(n), 0.0
    while t < dur:
        u = t / dur
        L = int(SR * .05)
        i = int(t * SR)
        k = np.arange(L) / SR
        f = r.uniform(900, 1500)
        clack = (np.sin(TAU * f * k) + .7 * np.sin(TAU * f * 1.72 * k)) * np.exp(-k * 90) + bp(r.normal(0, 1, L), 1200, 6500) * np.exp(-k * 70) * 1.4
        y[i:i + L] += clack * ((.55 + .45 * np.sin(TAU * 2.4 * t) ** 2) if up else .5 + .5 * u) * r.uniform(.7, 1)
        t += (1 / 26 + .02 * u) if up else 1 / (15 + 26 * u)
    rumble = lp(r.normal(0, 1, int(SR * dur)), 180) * np.linspace(.3, 1, int(SR * dur)) * 1.1
    k = tt(.8)
    bang = ring(210, .8, {1: 1, 1.52: .8, 2.3: .6, 3.7: .4, 5.2: .25}, 9, 4) + np.sin(TAU * 62 * k) * np.exp(-k * 16) * 1.6 + hp(r.normal(0, 1, len(k)), 1500) * np.exp(-k * 55)
    return fade(soft(reverb(mix((y, 0), (rumble, 0), (bang * (.55 if up else 1.5), dur)), .5, .12), 1.9, .85), .003, .2)


SOUNDS = {
    'shutter_down': (lambda: shutter(False), None, 40), 'shutter_up': (lambda: shutter(True), None, 40),
    'tell': (tell, None, 64), 'tell_heavy': (tell_heavy, None, 64),
    'blade': ([lambda s=s: blade(s) for s in range(3)], None, 32),
    'blade_heavy': ([lambda s=s: blade(7 + s, .5, 380, 1500, 1.4) for s in range(2)], None, 48),
    'comal': (comal, None, 48),
    'trompo_slam': (trompo_slam, None, 64), 'trompo_cut': (trompo_cut, None, 48), 'trompo_struck': ([lambda k=k: trompo_struck(k) for k in range(3)], None, 32), 'trompo_back': (trompo_back, None, 64),
    'trompo_hit': (trompo_hit, None, 64), 'trompo_down': (trompo_down, None, 64),
    'bell_high': (bell_high, None, 64), 'bell_low': (bell_low, None, 64), 'bell_twice': (bell_twice, None, 64),
    'salsa_spray': (salsa_spray, None, 48), 'salsa_boil': (salsa_boil, None, 48), 'salsa_erupt': (salsa_erupt, None, 64),
}


def main(argv):
    sheet = argv[argv.index('--sheet') + 1] if '--sheet' in argv else None
    want = [a for a in argv if a in SOUNDS] or list(SOUNDS)
    events, pics = read_sounds(), []
    for name in want:
        make, _, far = SOUNDS[name]
        many = make if isinstance(make, list) else [make]
        files = []
        for i, m in enumerate(many):
            y, f = m(), name + (f'_{i}' if len(many) > 1 else '')
            sfx.write_ogg(os.path.join(ASSETS, 'sounds/boss', f + '.ogg'), y)
            files.append({'name': f'papon:boss/{f}', 'attenuation_distance': far})
            print(f'{f}: {len(y) / SR:.2f} s, peak {np.abs(y).max():.2f}, rms {20 * np.log10(sfx.rms(y) + 1e-9):.1f} dB')
            if sheet:
                pics.append((f, y))
        events[f'boss.{name}'] = {'sounds': files, 'subtitle': f'subtitles.papon.boss.{name}'}
    write_sounds(events)
    if sheet:
        from PIL import Image
        ims = []
        for f, y in pics:
            p = f'{sheet}.{f}.png'
            sfx.spectrogram_png(sfx.pad(y, max(0, .05)), p, 512, 128, 12000, f)
            ims.append(Image.open(p).convert('RGB').resize((220, 200)))
            os.remove(p)
        out = Image.new('RGB', (220 * len(ims), 200))
        for i, im in enumerate(ims):
            out.paste(im, (220 * i, 0))
        out.save(sheet)


if __name__ == '__main__':
    main(sys.argv[1:])
