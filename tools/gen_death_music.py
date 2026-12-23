#!/usr/bin/env python3
"""The music of his death (BossState.DEATH, the Final Guardian; 2026-12-23): the band stops one instrument at a time, and one guitar is left.

  boss/cine_band_dies    his last song breaking off: the drums miss and stop, the singer's voice goes, the brass sags, the piano, and last the
                         bass, one note let ring. Cut out of the song itself (demucs stems of tools/src/song/persona_ideal.mp3, the user's
                         file: no file, this one is left as it is).
  boss/cine_last_guitar  a requinto alone in an empty bowl under his last words (synthesized: plucked strings, a wooden body, a hall), in the
                         song's key; it slows, and does not finish.
"""
import os
import sys

import numpy as np

import sfx
from geo_util import ASSETS, ROOT

SR = 44100
SONG = os.path.join(ROOT, 'tools/src/song/persona_ideal.mp3')
START, CLIP = 223.8868, 9.0                   # the climax, from its first beat


def stems(path):
    import librosa
    import torch
    from demucs.apply import apply_model
    from demucs.pretrained import get_model
    y, _ = librosa.load(path, sr=SR, mono=False, offset=START, duration=CLIP + 4)
    m = get_model('htdemucs_6s')
    m.eval()
    x = torch.tensor(y)[None]
    mu, sd = x.mean(), x.std()
    o = apply_model(m, (x - mu) / sd, device='cpu', shifts=1, overlap=0.25)[0] * sd + mu
    return {n: o[i].numpy().mean(0) for i, n in enumerate(m.sources)}


def sag(x, t0, t1, semis):
    """x to t0 as it is, then its pitch slipping down {semis} by t1 (the breath going out of it)."""
    n = len(x)
    t = np.arange(n) / SR
    k = np.clip((t - t0) / (t1 - t0), 0, 1)
    rate = 2 ** (-semis * k * k / 12)
    pos = np.cumsum(rate) - rate[0]
    return np.interp(pos, np.arange(n), x)


def until(x, t0, t1):
    t = np.arange(len(x)) / SR
    k = np.clip((t - t0) / (t1 - t0), 0, 1)
    return x * (1 - k * k * (3 - 2 * k))


def band_dies(st):
    n = int(8.0 * SR)
    s = {k: v[:n].copy() for k, v in st.items()}
    out = until(s['drums'], 0.62, 0.7) + until(sag(s['vocals'], 0.7, 1.7, 3), 1.1, 1.7) + until(sag(s['other'], 1.3, 2.6, 4), 1.7, 2.6) \
        + until(sag(s['guitar'], 1.8, 3.0, 2), 2.2, 3.0) + until(sag(s['piano'], 2.4, 3.8, 1), 3.0, 3.8) + until(sag(s['bass'], 3.6, 5.6, 2), 4.0, 5.6)
    wet = sfx.reverb(out, sec=3.4, wet=0.5, dark=3800)[:n]
    k = np.clip(np.arange(len(wet)) / SR / 3.0, 0, 1)
    y = out[:len(wet)] * (1 - k) + wet * k                     # the bowl empties round it
    return sfx.fade(sfx.norm(y, 0.92), 0.004, 0.8)


def pluck(f, sec, bright=0.5, amp=1.0, seed=0):
    """A nylon string (Karplus-Strong with a fractional delay and a pick position)."""
    n = int(sec * SR)
    p = SR / f - 0.5
    d = int(p)
    fr = p - d
    r = np.random.default_rng(seed)
    e = r.uniform(-1, 1, d + 2)
    for _ in range(int(2 + 5 * (1 - bright))):
        e = 0.5 * (e + np.roll(e, 1))
    q = max(1, int(d * 0.22))
    e = e - np.roll(e, q)
    e /= np.abs(e).max() + 1e-9
    y = np.zeros(n + d + 3)
    y[:d + 2] = e
    g = 0.5 ** (1 / (f * (1.9 if f < 160 else 1.3)))
    block = max(1, d - 2)
    for i in range(d + 2, len(y), block):
        j = np.arange(i, min(len(y), i + block))
        a, b, c = y[j - d], y[j - d - 1], y[j - d - 2]
        y[j] = g * (0.5 * ((1 - fr) * a + fr * b) + 0.5 * ((1 - fr) * b + fr * c))
    y = y[:n]
    return y * amp


MIDI = {'C': 0, 'D': 2, 'E': 4, 'F': 5, 'G': 7, 'A': 9, 'B': 11}


def hz(name):
    acc = name.count('#') - name[1:].count('b')
    return 440 * 2 ** ((MIDI[name[0]] + acc + 12 * (int(name[-1]) + 1) - 69) / 12)


# (beat, notes, loudness): broken chords, a melody over them, each bar slower than the last; the final A7 never comes home
TUNE = [(0, 'D3', .8), (.5, 'A3', .5), (1, 'D4', .55), (1.5, 'F4', .75), (2, 'E4', .6), (2.5, 'D4', .6),
        (3, 'Bb2', .8), (3.5, 'F3', .5), (4, 'Bb3', .5), (4.5, 'D4', .75), (5, 'F4', .65), (5.5, 'A4', .8),
        (6, 'G2', .8), (6.5, 'D3', .5), (7, 'Bb3', .5), (7.5, 'G4', .8), (8, 'F4', .6), (8.5, 'D4', .55),
        (9, 'A2', .8), (9.5, 'E3', .5), (10, 'A3', .5), (10.5, 'E4', .7), (11, 'C#4', .7),
        (12, 'D3', .7), (12.5, 'A3', .45), (13, 'F4', .7), (13.5, 'E4', .5), (14, 'D4', .6),
        (15, 'G2', .65), (15.6, 'Bb3', .45), (16.2, 'D4', .6), (17, 'A2', .6), (17.7, 'G3', .4), (18.4, 'C#4', .5), (19.4, 'E4', .55)]


def last_guitar(shift, sec=19.0):
    n = int(sec * SR)
    y = np.zeros(n)
    t, last = 0.05, 0.0
    r = np.random.default_rng(4)
    for i, (beat, note, amp) in enumerate(TUNE):
        t += (beat - last) * (0.5 + 0.0145 * beat)               # slowing all the way
        last = beat
        a = int((t + r.uniform(-0.012, 0.012)) * SR)
        if a < 0 or a >= n:
            continue
        f = hz(note) * 2 ** (shift / 12)
        q = pluck(f, 4.2, 0.45 + 0.35 * amp, amp, seed=i)
        q = q[:n - a]
        y[a:a + len(q)] += q
    body = y + 0.9 * sfx.bp(y, 95, 125) + 0.6 * sfx.bp(y, 190, 240)
    body = sfx.lp(body, 5200)
    out = sfx.reverb(body, sec=3.8, wet=0.42, dark=3600)[:n]
    print('guitar: last note at %.1f s' % t)
    return sfx.fade(sfx.norm(out, 0.8), 0.004, 1.5)


def key_of(y):
    """Semitones from D minor to the song's key (minor or relative major), nearest way."""
    import librosa
    c = librosa.feature.chroma_cqt(y=y, sr=SR).mean(1)
    minor = np.array([6.33, 2.68, 3.52, 5.38, 2.6, 3.53, 2.54, 4.75, 3.98, 2.69, 3.34, 3.17])
    major = np.array([6.35, 2.23, 3.48, 2.33, 4.38, 4.09, 2.52, 5.19, 2.39, 3.66, 2.29, 2.88])
    best = max([(np.corrcoef(np.roll(p, k), c)[0, 1], k if p is minor else (k - 3) % 12) for p in (minor, major) for k in range(12)], key=lambda v: v[0])
    d = (best[1] - 2 + 6) % 12 - 6
    print('key: minor on %d (%.2f), %+d from D minor' % (best[1], best[0], d))
    return d


def main():
    shift = 0
    src = next((p for p in (SONG, os.path.join(ROOT, '../Papon/tools/src/song/persona_ideal.mp3')) if os.path.exists(p)), None)
    if src:
        st = stems(src)
        shift = key_of(st['piano'] + st['bass'] + st['other'])
        sfx.write_ogg(os.path.join(ASSETS, 'sounds/boss/cine_band_dies.ogg'), band_dies(st))
    g = last_guitar(shift)
    sfx.write_ogg(os.path.join(ASSETS, 'sounds/boss/cine_last_guitar.ogg'), g)
    if '--look' in sys.argv:
        sfx.spectrogram_png(g, sys.argv[sys.argv.index('--look') + 1], fmax=3000)


if __name__ == '__main__':
    main()
