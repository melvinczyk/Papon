#!/usr/bin/env python3
"""The finale's song as the show plays it (docs/FINALE.md §9): the four play what is on the record.

Input (the user's file, gitignored, never downloaded): tools/src/song/impression.mp3 ("The Impression That I Get").
Splits it (demucs htdemucs_6s, cached in tools/.cache/song_finale), then writes
  assets/papon/song/impression.json      beats, bars, every kick / snare / hat / crash, guitar strums, bass notes, horn notes, the singer's
                                         mouth (Rhubarb) and loudness: finale/Beat reads it, so do the simulator and the animatic
  assets/papon/sounds/music/impression/{a,b}.ogg     the record, in two parts: the power goes out at SPLIT

  python3.11 tools/gen_show_song.py [--audio]
"""
import json
import os
import subprocess
import sys

import librosa
import numpy as np
import scipy.signal as ss
import soundfile as sf

from geo_util import read_sounds, write_sounds

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
ASSETS = os.path.join(ROOT, 'src/main/resources/assets/papon')
SRC = os.path.join(ROOT, 'tools/src/song/impression.mp3')
CACHE = os.path.join(ROOT, 'tools/.cache/song_finale')
STEMS = os.path.join(CACHE, 'htdemucs_6s/impression')
SR = 22050
RATE = 20            # envelopes per second: one a tick
LUFS = -13.0         # under his voice and the fight's songs (the scene's mix)


def stems():
    if not os.path.exists(os.path.join(STEMS, 'drums.wav')):
        subprocess.run([sys.executable, '-m', 'demucs', '-n', 'htdemucs_6s', '-o', CACHE, SRC], check=True)
    out = {}
    for n in ('vocals', 'drums', 'bass', 'guitar', 'other'):
        x, sr = sf.read(os.path.join(STEMS, n + '.wav'))
        out[n] = librosa.resample(x.mean(1).astype(np.float32), orig_sr=sr, target_sr=SR)
    return out


def band(y, lo, hi):
    sos = ss.butter(4, [lo, hi] if lo else hi, 'band' if lo else 'low', fs=SR, output='sos')
    return ss.sosfiltfilt(sos, y).astype(np.float32)


def env(y, pct=98):
    h = SR // RATE
    k = len(y) // h
    e = np.sqrt((y[:k * h].reshape(k, h) ** 2).mean(1))
    return np.clip(e / (np.percentile(e, pct) + 1e-9), 0, 1)


FADE = (146.0, 188.0)      # the record fades itself out from here: the last chorus and the last hit were next to silence (2026-12-21)
FULL = -10.0               # dB of the file: how loud the band is before it


def unfade(x, sr):
    """The gain that keeps the band as loud to the last hit as it was: {seconds, gain}; the last hit's own ring dies by itself."""
    at = np.arange(FADE[0], FADE[1] + 0.01, 1.0)
    lv = np.array([20 * np.log10(np.sqrt((x[int((t - 1.5) * sr):int((t + 1.5) * sr)] ** 2).mean()) + 1e-6) for t in at])
    lv = np.convolve(np.pad(lv, 2, mode='edge'), np.ones(5) / 5, 'valid')
    g = 10 ** (np.clip(FULL - lv, 0, 16) / 20)
    g[0] = 1
    return at, np.maximum(1, g)


def hits(y, delta, wait=0.09, floor=0.12):
    """[time s, strength 0..1] of each attack in a band."""
    hop = 128
    o = librosa.onset.onset_strength(y=y, sr=SR, hop_length=hop)
    o /= np.percentile(o, 99.5) + 1e-9
    f = librosa.onset.onset_detect(onset_envelope=o, sr=SR, hop_length=hop, delta=delta, wait=int(wait * SR / hop), normalize=False)
    rms = librosa.feature.rms(y=y, frame_length=1024, hop_length=hop)[0]
    rms /= np.percentile(rms, 99) + 1e-9
    out = []
    for i in f:
        v = float(min(1, rms[i:i + 8].max()))
        if v > floor:
            out.append([round(i * hop / SR, 3), round(v, 2)])
    return out


def mouth():
    out = os.path.join(CACHE, 'mouth.json')
    if not os.path.exists(out):
        import glob
        rh = sorted(glob.glob(os.path.join(ROOT, 'tools/.cache/rhubarb/*/rhubarb')))[0]
        subprocess.run([rh, '-r', 'phonetic', '--extendedShapes', 'GHX', '-f', 'json', '-o', out, os.path.join(CACHE, 'vox.wav')], check=True)
    return [[round(c['start'], 2), c['value']] for c in json.load(open(out))['mouthCues']]


def main():
    s = stems()
    d = s['drums']
    o = librosa.onset.onset_strength(y=d, sr=SR, hop_length=256)
    _, b = librosa.beat.beat_track(onset_envelope=o, sr=SR, hop_length=256, units='time', start_bpm=184, tightness=300)
    step = float(np.median(np.diff(b)))
    while b[0] > step:
        b = np.insert(b, 0, b[0] - step)
    while b[-1] < 190:
        b = np.append(b, b[-1] + step)
    kick = hits(band(d, 0, 110), 0.10, 0.12, 0.25)
    snare = hits(band(d, 170, 420) + 0.6 * band(d, 1800, 5000), 0.16, 0.14, 0.34)
    kt = np.array([k[0] for k in kick])
    # the bar line: of the four phases, the one the kick lands on and the snare does not
    st = np.array([k[0] for k in snare])
    def near(x, t): return float(np.mean([np.min(np.abs(x - q)) < 0.05 for q in t]))
    sc = [near(kt, b[p::4]) + near(kt, b[p + 2::4]) * 0.3 - near(st, b[p::4]) for p in range(4)]
    phase = int(np.argmax(sc))
    print('bpm %.1f, bar phase %d %s' % (60 / step, phase, np.round(sc, 2)))
    hat = hits(ss.sosfiltfilt(ss.butter(4, 7000, 'high', fs=SR, output='sos'), d).astype(np.float32), 0.05, 0.09, 0.08)
    hi = ss.sosfiltfilt(ss.butter(4, 5000, 'high', fs=SR, output='sos'), d).astype(np.float32)
    he = env(hi)
    crash = [h for h in hits(hi, 0.3, 0.6, 0.6) if he[min(len(he) - 1, int(h[0] * RATE) + 7)] > 0.42]
    strum = hits(s['guitar'], 0.10, 0.10, 0.12)
    bass = hits(s['bass'], 0.08, 0.14, 0.18)
    f0, vo, _ = librosa.pyin(librosa.resample(s['bass'], orig_sr=SR, target_sr=8000), fmin=36, fmax=260, sr=8000, frame_length=1024, hop_length=400)
    midi = np.where(vo, 12 * np.log2(np.nan_to_num(f0, nan=440.0) / 440) + 69, 0)
    for n in bass:
        w = midi[int(n[0] * 20) + 1:int(n[0] * 20) + 5]
        w = w[w > 0]
        n.append(int(round(np.median(w))) if len(w) else 40)
    horn = hits(band(s['other'], 250, 5000), 0.10, 0.11, 0.18)
    sf.write(os.path.join(CACHE, 'vox.wav'), s['vocals'], SR, subtype='PCM_16')
    # the split: the first beat at the quiet verse (the band falls away about 1:55)
    dl = env(d)
    bars = b[phase::4]
    q = [t for t in bars if 112 < t < 119]
    split = 115.10                      # (2026-12-21) the solo's last ring, just before the quiet verse's first word: he leans in to sing, and the power goes
    song, sr = sf.read(SRC)
    at, up = unfade(song, sr)
    print('unfade dB', np.round(20 * np.log10(up), 0).astype(int).tolist())

    def loud(y):
        e = env(y)
        return [round(float(v), 2) for v in np.clip(e * np.interp(np.arange(len(e)) / RATE, at, up), 0, 1)]
    j = dict(title='The Impression That I Get', length=round(librosa.get_duration(path=SRC), 2), rate=RATE, phase=phase, split=round(float(split), 3),
             beats=[round(float(x), 3) for x in b], kick=kick, snare=snare, hat=hat, crash=crash, strum=strum, bass=bass, horn=horn, mouth=mouth(),
             voice=loud(s['vocals']), horns=loud(s['other']),
             guitar=loud(s['guitar']))
    os.makedirs(os.path.join(ASSETS, 'song'), exist_ok=True)
    with open(os.path.join(ASSETS, 'song/impression.json'), 'w') as f:
        json.dump(j, f, separators=(',', ':'))
    print({k: len(v) if hasattr(v, '__len__') and not isinstance(v, str) else v for k, v in j.items()})
    print('crashes', [c[0] for c in crash])
    out = os.path.join(ASSETS, 'sounds/music/impression')
    if '--audio' in sys.argv or not os.path.exists(out + '/b.ogg'):
        os.makedirs(out, exist_ok=True)
        import pyloudnorm
        from master_music import limit
        x, sr = song, sr
        gain = 10 ** ((LUFS - pyloudnorm.Meter(sr).integrated_loudness(x)) / 20)
        print('gain %.2f' % gain)
        x = limit(x * np.interp(np.arange(len(x)) / sr, at, up)[:, None] * gain, sr) / gain
        k = int(split * sr)
        # the power cut is in the recording: its last notes run down like a tape as the amps die
        m = int(0.9 * sr)
        at = k + np.cumsum(np.linspace(1, 0.05, m) ** 1.5)
        i = np.minimum(at.astype(int), len(x) - 2)
        down = (x[i] + (x[i + 1] - x[i]) * (at - i)[:, None]) * np.linspace(1, 0, m)[:, None] ** 0.7
        for n, y in (('a', np.concatenate([x[:k], down]) * gain), ('b', x[k:] * gain)):
            y = y.astype(np.float32)
            edge = int(0.01 * sr)
            y[:edge] *= np.linspace(0, 1, edge)[:, None]
            y[-edge:] *= np.linspace(1, 0, edge)[:, None]
            with sf.SoundFile('%s/%s.ogg' % (out, n), 'w', sr, y.shape[1], format='OGG', subtype='VORBIS') as f:
                for i in range(0, len(y), 65536):          # one big write overflows libsndfile's stack
                    f.write(y[i:i + 65536])
        snd = read_sounds()
        for n in 'ab':
            snd['music.impression.' + n] = {'sounds': [{'name': 'papon:music/impression/' + n, 'stream': True}]}
        write_sounds(snd)


if __name__ == '__main__':
    main()
