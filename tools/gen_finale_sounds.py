"""The finale's own sounds (synthesized: tools/sfx.py), into sounds/finale/ and sounds.json:

  finale.night   a 12 s seamless loop: field crickets near and far (each its own pitch and tempo, chirps of 3-4 pulses), a distant
                 chorus of tree crickets, a breath of wind. Act I's night at the truck (OfrendaScript: comes in first, out of the black).

  python3 tools/gen_finale_sounds.py [--sheet out.png]
"""
import os
import sys

import numpy as np

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import geo_util  # noqa: E402
import sfx  # noqa: E402
from sfx import SR, TAU  # noqa: E402

OUT = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'src', 'main', 'resources', 'assets', 'papon', 'sounds', 'finale')
LOOP = 12.0


def cricket(f, period, pulses, gain, pan_seed, start=0.0):
    """One field cricket: every `period` s a chirp of `pulses` sine pulses at `f` (each 14 ms, 13 ms apart, a little falling), its
    period a divisor of the loop so it comes round exactly; now and then a chirp left out (it pauses), never at the seam."""
    n = int(LOOP * SR)
    y = np.zeros(n)
    rng = sfx.rng_of(pan_seed)
    k = int(round(LOOP / period))
    period = LOOP / k
    pulse = int(0.014 * SR)
    gap = int(0.013 * SR)
    env = np.sin(np.linspace(0, np.pi, pulse)) ** 1.5
    t = np.arange(pulse) / SR
    for i in range(k):
        if 0 < i < k - 1 and rng.random() < 0.12:
            continue
        at = int(((start + i * period) % LOOP) * SR)
        for p in range(pulses):
            ff = f * (1 - 0.012 * p) * (1 + rng.normal(0, 0.002))
            s = np.sin(TAU * ff * t + rng.random() * TAU) + 0.18 * np.sin(TAU * 2 * ff * t)
            a = at + p * (pulse + gap)
            idx = (np.arange(pulse) + a) % n
            y[idx] += s * env * (0.85 + 0.15 * rng.random())
    return y * gain


def chorus(gain, seed):
    """Tree crickets far off: a steady trill near 2.9 kHz (noise in a narrow band, beating at ~40 Hz), very low."""
    n = int(LOOP * SR)
    rng = sfx.rng_of(seed)
    x = rng.normal(0, 1, n + SR)
    band = sfx.bp(x, 2700, 3150, order=3)[:n]
    t = np.arange(n) / SR
    trill = 0.55 + 0.45 * np.sin(TAU * 40 * t) ** 2
    swell = 0.8 + 0.2 * np.sin(TAU * t / LOOP * 2)
    return band * trill * swell * gain


def wind(gain, seed):
    n = int(LOOP * SR)
    rng = sfx.rng_of(seed)
    x = sfx.lp(rng.normal(0, 1, n), 420, order=2)
    t = np.arange(n) / SR
    gust = 0.6 + 0.4 * np.sin(TAU * t / LOOP + 1.3) * np.sin(TAU * 3 * t / LOOP)
    return x * gust * gain




def night():
    parts = [
        cricket(4480, 0.60, 3, 1.00, 1, 0.05),     # the near one, left of the altar
        cricket(4210, 0.48, 4, 0.55, 2, 0.21),
        cricket(4720, 0.75, 3, 0.32, 3, 0.37),
        cricket(3990, 0.40, 3, 0.20, 4, 0.11),     # far, quick
        cricket(4600, 0.92, 4, 0.14, 5, 0.66),
    ]
    y = sum(parts)
    # the room: the chirps in a little night air (the reverb's tail folded back over the start so the loop is seamless)
    n = len(y)
    wet = sfx.reverb(np.concatenate([y, y[:SR]]), sec=1.2, wet=0.35, dark=6500)
    tail = wet[n:n + SR] if len(wet) > n else np.zeros(SR)
    y = wet[:n].copy()
    y[:len(tail)] += tail[:min(len(tail), n)]
    y = y + chorus(0.035, 9) + wind(0.05, 11)
    return y / (np.abs(y).max() + 1e-9) * 0.8


def main():
    y = night()
    sfx.write_ogg(os.path.join(OUT, 'night.ogg'), y)
    sounds = geo_util.read_sounds()
    sounds['finale.night'] = {'category': 'ambient', 'sounds': [{'name': 'papon:finale/night', 'stream': True}]}
    geo_util.write_sounds(sounds)
    print('finale.night', round(len(y) / SR, 2), 's')
    if '--sheet' in sys.argv:
        sfx.spectrogram_png(np.tile(y, 2), sys.argv[sys.argv.index('--sheet') + 1], label='finale.night x2')


if __name__ == '__main__':
    main()
