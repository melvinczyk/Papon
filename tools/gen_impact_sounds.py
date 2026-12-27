"""The weight under a blow (client/ImpactFx): boss.impact, a landing, and boss.impact_great, one the whole bowl feels: a crack, a drop too low to be a note, and the place coming down after. They lie
under the move's own sound. python3.11 tools/gen_impact_sounds.py [--sheet out.png]"""
import os, sys
import numpy as np
import sfx
from geo_util import read_sounds, write_sounds

SR, TAU = sfx.SR, 2 * np.pi
ASSETS = os.path.join(os.path.dirname(os.path.abspath(__file__)), '../src/main/resources/assets/papon')


def blow(dur, top, low, fall, tail, seed):
    r, t = sfx.rng_of(seed), sfx.tt(dur)
    n = lambda: r.normal(0, 1, len(t))
    sub = np.sin(np.cumsum(TAU * (low + (top - low) * np.exp(-t * 16)) / SR)) * np.exp(-t * fall) * np.minimum(1, t / .002)
    crack = sfx.hp(n(), 1400) * np.exp(-t * 95) * .8 + sfx.bp(n(), 300, 2600) * np.exp(-t * 26) * .7
    body = sfx.lp(n(), 260) * np.exp(-t * fall * 1.3) * 1.5
    # what comes down after it
    late = np.clip((t - .09) / .12, 0, 1)
    rubble = (sfx.bp(n(), 180, 1500) * .3 + sfx.crackle(len(t), 34, .5, seed, 700)) * late * np.exp(-t * 3.2) * tail
    y = sfx.soft(sub * 1.5 + crack + body, 2.2) + rubble
    return sfx.fade(sfx.norm(sfx.reverb(y, 1.6, .16, seed=seed)[:len(t)], .95), .001, .25)


SOUNDS = {'impact': ([lambda s=s: blow(1.1, 120, 40, 5.5, .5, s) for s in (3, 7, 12)], 96),
          'impact_great': ([lambda s=s: blow(2.4, 150, 29, 2.3, .9, s) for s in (21, 34)], 160)}

if __name__ == '__main__':
    events, pics = read_sounds(), []
    for name, (many, far) in SOUNDS.items():
        files = []
        for i, make in enumerate(many):
            y = make()
            sfx.write_ogg(os.path.join(ASSETS, 'sounds/boss', f'{name}_{i}.ogg'), y)
            files.append({'name': f'papon:boss/{name}_{i}', 'attenuation_distance': far})
            print(f'{name}_{i}: {len(y) / SR:.2f} s, peak {np.abs(y).max():.2f}, rms {20 * np.log10(sfx.rms(y) + 1e-9):.1f} dB')
            pics.append((f'{name}_{i}', y))
        events[f'boss.{name}'] = {'sounds': files}
    write_sounds(events)
    if '--sheet' in sys.argv:
        from PIL import Image
        out = Image.new('RGB', (380 * len(pics), 260))
        for i, (n, y) in enumerate(pics):
            sfx.spectrogram_png(y, '/tmp/_impact.png', 2048, 256, 6000, n)
            out.paste(Image.open('/tmp/_impact.png').convert('RGB').resize((380, 260)), (380 * i, 0))
        os.remove('/tmp/_impact.png')
        out.save(sys.argv[sys.argv.index('--sheet') + 1])
