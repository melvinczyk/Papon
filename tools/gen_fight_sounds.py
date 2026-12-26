#!/usr/bin/env python3
"""The sounds of the fight on foot (2026-12-26): what warns you, and what his kitchen sounds like going past your ear. Synthesized (tools/sfx.py), short, dry, mastered so that a warning is heard over the music.

  boss/tell            a blow is coming that a step aside gets you out of: light off a clean edge
  boss/tell_heavy      one that goes through a shield, or that you had better not be near: the edge dragged, a growl under it
  boss/blade_0..2      his spatula and his cleavers through the air
  boss/blade_heavy_0..1  the same with all of him behind it
  boss/comal           the comal on the ground: a pan the size of a table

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
