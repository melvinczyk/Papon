"""The aura farm's own sounds (scene 3: boss/AuraCues): two palms, a heel in the sand over a hollow floor, teeth on a stem, a kiss; and the names its stands and rockets go by.
  python3.11 tools/gen_aura_sounds.py [--events: only the names]"""
import os

import numpy as np

from geo_util import ASSETS, read_sounds, write_sounds
from sfx import SR, TAU, bp, drum, hp, lp, mix, reverb, rng_of, tt, write_ogg


def noise(sec, seed):
    return rng_of(seed).normal(0, 1, len(tt(sec)))


def palma(seed=1):
    """A flamenco clap in an empty bowl: a hard edge, the cup of the hands, and the stands giving it back."""
    t = tt(.16)
    y = bp(noise(.16, seed), 900, 5200) * np.exp(-t * 95) + .7 * bp(noise(.16, seed + 1), 500, 1400) * np.exp(-t * 60) + .5 * hp(noise(.16, seed + 2), 5000) * np.exp(-t * 220)
    return reverb(y, sec=1.1, wet=.22, pre=.03, dark=4200, seed=seed)


def heel(seed=5):
    t = tt(.3)
    wood = sum(a * np.sin(TAU * f * t) * np.exp(-t * d) for f, a, d in ((168, 1.0, 26), (291, .5, 38), (512, .28, 60)))
    y = mix(wood, .8 * drum(62, .3, .6, seed), .6 * bp(noise(.3, seed), 1200, 6500) * np.exp(-t * 70))
    return reverb(y, sec=1.2, wet=.2, pre=.03, dark=3000, seed=seed)


def chomp(seed=9):
    """Teeth shut, and the stem gives."""
    t = tt(.28)
    snap = hp(noise(.28, seed), 1800) * np.exp(-t * 120)
    crisp = sum(np.roll(bp(noise(.28, seed + i), 1500, 7000) * np.exp(-t * 160), int(SR * at)) * a for i, (at, a) in enumerate(((.022, .7), (.041, .5), (.07, .35))))
    return snap + crisp + .8 * lp(noise(.28, seed + 9), 700) * np.exp(-t * 60)


def smack(seed=13):
    """Mwah: lips drawing in, and the pop of them coming apart."""
    n = .34
    t = tt(n)
    draw = bp(noise(n, seed), 1600, 5200) * np.clip(t / .15, 0, 1) ** 2 * (t < .17) * .35
    p = np.clip(t - .17, 0, None)
    on = (t >= .17)
    f = 620 + 1500 * np.clip(p / .03, 0, 1)
    pop = np.sin(np.cumsum(TAU * f / SR)) * np.exp(-p * 70) * on + .5 * hp(noise(n, seed + 1), 3000) * np.exp(-p * 190) * on
    return draw + pop


# the stands and the rockets as scene 3 has them (AuraCues): heard all over the bowl at whatever level they are given, which a sound of vanilla's reach can not be
BOWL = {'roar': ['papon:crowd/roar_rec_a', 'papon:crowd/roar_rec_b', 'papon:crowd/roar_rec_c'], 'chant': ['papon:crowd/chant'], 'swoon': ['papon:crowd/swoon'], 'gasp': ['papon:crowd/gasp'], 'cannon': ['papon:finale/pop'],
        'launch': ['minecraft:fireworks/launch1'], 'burst': ['minecraft:fireworks/largeblast1'], 'burst_small': ['minecraft:fireworks/blast1'], 'twinkle': ['minecraft:fireworks/twinkle1']}


if __name__ == '__main__':
    import sys
    s = read_sounds()
    if '--events' not in sys.argv:
        for name, y, peak in (('palma', palma(), .9), ('heel', heel(), .95), ('chomp', chomp(), .85), ('smack', smack(), .8)):
            write_ogg(os.path.join(ASSETS, 'sounds/finale/aura_%s.ogg' % name), y, peak)
            s['aura.' + name] = {'category': 'neutral', 'sounds': [{'name': 'papon:finale/aura_' + name}]}
    for name, files in BOWL.items():
        s['aura.' + name] = {'category': 'ambient', 'sounds': [{'name': f, 'attenuation_distance': 96} for f in files]}
    write_sounds(s)
    print('aura.palma heel chomp smack', *BOWL)
