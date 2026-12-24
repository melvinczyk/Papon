#!/usr/bin/env python3
"""One phrase of a built line said again, the rest of the line left exactly as it is.

(2026-12-24, the user: "retake ONLY 'such poor hospitality' because the rest of that line is good, just 'such poor hospitality' is bad because
he is asking a question": its pitch climbed 9 semitones to the end of "hospitality".) The takes are cloned from the kept words of the same line
(his voice in that very breath) and from his animated reference; the pick wants the words right, his voice, and an ending that falls.

  python3.11 tools/patch_line.py apology --take     takes on Modal (tools/.cache/voice/takes/apology.poor_*.wav)
  python3.11 tools/patch_line.py apology            pick, splice into the built line, lips and tracks again; --use N pins a take
"""
import io
import json
import os
import sys
import tempfile

import numpy as np
import soundfile

import gen_boss_voice as g

# line: (the phrase, from, to: cut in the silences round it, the words kept before and after it, texts to try, how it is said)
PATCH = {
    'apology': ('poor', 2.09, 3.50, ("My apologies, amigo.", "Making my guest wait like that."),
                ("Such poor hospitality.", "Such POOR hospitality.", "Such... poor hospitality."),
                g.NATURAL + 'You are %s, owning up to a fault, warm and rueful, shaking your head at yourself. This is a plain STATEMENT, never a question: lean on '
                '"poor", then the voice steps DOWN through "hospitality" and lands low and final on its last syllable, as at a full stop.' % g.STAR),
}


def built(line):
    y, sr = soundfile.read(os.path.join(g.ASSETS, 'sounds/voice/boss2/%s.ogg' % line), dtype='float32')
    return (y if y.ndim == 1 else y.mean(1)), sr


def take(line):
    name, a, b, kept, texts, how = PATCH[line]
    y, sr = built(line)
    own = np.concatenate([y[int(0.24 * sr):int(a * sr)], np.zeros(int(0.25 * sr), np.float32), y[int(b * sr):]])
    refs = dict(g.references(), own=[g.wav_bytes(own, sr), ' '.join(kept)])
    if g.MODAL_PROFILE:
        os.environ['MODAL_PROFILE'] = g.MODAL_PROFILE
    import modal
    import voice_modal
    key = '%s.%s' % (line, name)
    batch = [dict(id='%s@%s%d' % (key, r, i), text=t + g.PAD, ref=r, instruct=how, gen={'temperature': 0.85}) for r in ('own', 'animated') for i, t in enumerate(texts)]
    with modal.enable_output(), voice_modal.app.run():
        done = {}
        for r in voice_modal.clone.map([refs] * 2, [batch[0::2], batch[1::2]], [8] * 2):
            done.update(r)
    os.makedirs(os.path.join(g.CACHE, 'takes'), exist_ok=True)
    meta = []
    for i, t in sorted(done.items()):
        for q in t:
            w, r = soundfile.read(io.BytesIO(q['wav']), dtype='float32')
            said = [x for x in q.get('words', []) if g.norm(x[0])]
            cut = g.cut_pad(w, r, said, 3)
            cut = cut if cut is not None else g.cut_pad(w, r, said, 3, 0.03)
            k = len(meta)
            with open(g.take_path(key, k), 'wb') as f:
                f.write(g.wav_bytes(w if cut is None else cut, r))
            meta.append({'from': i, 'heard': ' '.join(q['heard'].split()[:3]), 'sim': q.get('sim'), 'uncut': cut is None, 'words': said[:3]})
    json.dump(meta, open(os.path.join(g.CACHE, key + '.json'), 'w'), indent=1)


def measure(job):
    """One take: how it ends, how far apart its words are (a phrase, not three words), its melody (semitones: the first half, the last of it)."""
    import librosa
    key, k, t = job
    y, sr = soundfile.read(g.take_path(key, k), dtype='float32')
    y = g.trim(y, sr, -36)
    e, z = g.ending(y, sr), librosa.resample(y, orig_sr=sr, target_sr=16000)
    f, v, _ = librosa.pyin(z, fmin=60, fmax=400, sr=16000, frame_length=1024, hop_length=160)
    st = 12 * np.log2(np.where(v, f, np.nan))
    st = np.where(st > 97, np.nan, st)                       # (octave slips on the breath of "such")
    db = 20 * np.log10(np.sqrt([np.mean(z[i:i + 160] ** 2) for i in range(0, len(z) - 160, 160)]) + 1e-6)
    gap = run = 0
    for q in (db < db.max() - 30)[5:-15]:
        run = run + 1 if q else 0
        gap = max(gap, run)
    m = len(st) // 2
    med = lambda x: float(np.nanmedian(x)) if np.count_nonzero(~np.isnan(x)) else 0.0
    good = st[~np.isnan(st)]
    return dict(t, k=k, secs=len(y) / sr, end=e, gap=gap / 100, first=med(st[:m]), last=float(np.median(good[-8:])) if len(good) > 8 else 0.0, err=g.wer('Such poor hospitality', t['heard']), up=g.rises(e))


def pick(line):
    from concurrent.futures import ProcessPoolExecutor
    key = '%s.%s' % (line, PATCH[line][0])
    with ProcessPoolExecutor(6) as p:
        out = list(p.map(measure, [(key, k, t) for k, t in enumerate(json.load(open(os.path.join(g.CACHE, key + '.json'))))]))
    # said right, whole, a statement, in one breath; then the longest way down from the first words to the last
    return sorted(out, key=lambda t: (t['uncut'], t['err'], t['up'], t['gap'] > 0.14, -(t['sim'] or 0) * 40 - min(t['first'] - t['last'], 12)))


def splice(line, k):
    import pyloudnorm
    name, a, b = PATCH[line][:3]
    y, sr = built(line)
    p, r = soundfile.read(g.take_path('%s.%s' % (line, name), k), dtype='float32')
    p = g.trim(p, r, -36, 0.02, 0.10)
    if r != sr:
        import librosa
        p = librosa.resample(p, orig_sr=r, target_sr=sr)
    old, meter = y[int(a * sr):int(b * sr)], lambda x: pyloudnorm.Meter(sr, block_size=min(0.4, 0.9 * len(x) / sr)).integrated_loudness(x)
    p = p * 10 ** ((meter(old) - 0.5 - meter(p)) / 20)
    p = np.clip(p, -0.94, 0.94)
    gap = lambda s: np.zeros(int(s * sr), np.float32)
    y = np.concatenate([y[:int(a * sr)], gap(0.05), p, gap(0.12), y[int(b * sr):]]).astype(np.float32)
    text, mood = g.LINES[line]
    with tempfile.TemporaryDirectory() as tmp:
        wav = os.path.join(tmp, 'l.wav')
        soundfile.write(wav, y, sr, subtype='PCM_16')
        mouth = g.rhubarb(wav, text)
    env, pitch, acc = g.tracks(y, sr)
    soundfile.write(os.path.join(g.ASSETS, 'sounds/voice/boss2/%s.ogg' % line), y, sr, format='OGG', subtype='VORBIS')
    path = os.path.join(g.ASSETS, 'voice/boss2.json')
    data = json.load(open(path, encoding='utf-8'))
    data['lines'][line] = {'len': round(len(y) / sr, 3), 'mood': mood, 'mouth': mouth, 'env': [round(float(v), 3) for v in env],
                           'pitch': [round(float(v), 2) for v in pitch], 'accent': [round(float(v), 3) for v in acc]}
    with open(path, 'w', newline='\n') as f:
        json.dump(data, f, separators=(',', ':'))
    print(line, 'is now %.2f s, the phrase %.2f to %.2f' % (len(y) / sr, a + 0.05, a + 0.05 + len(p) / sr))


if __name__ == '__main__':
    line = sys.argv[1]
    if '--take' in sys.argv:
        take(line)
    best = pick(line)
    for t in best[:14]:
        print('%2d %-26s sim %.3f err %.2f %.2fs gap %.2f  %5.1f -> %5.1f  %s | %s' % (t['k'], t['from'], t['sim'] or 0, t['err'], t['secs'], t['gap'], t['first'], t['last'], 'UP  ' if t['up'] else 'down', t['heard']))
    if '--take' not in sys.argv and '--list' not in sys.argv:
        splice(line, int(sys.argv[sys.argv.index('--use') + 1]) if '--use' in sys.argv else best[0]['k'])
