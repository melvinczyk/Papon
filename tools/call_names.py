#!/usr/bin/env python3
"""His two gods' names, and "Come down and meet the one who wants my throne!" (2026-12-24, the user: "fix the names Papon says for them because they are horrendous, and his line 'come down...'
because he says 'my throne' too late"). A name shouted on its own by an English voice came out in pieces: here he speaks SPANISH, the name comes at the end of a phrase ("Ven a mi, gran ...") and is cut
out of it where the k of it closes; the line is one sentence with not a mark in it to stop at (it had half a second of nothing after "down" and nearly one before "MY THRONE").

  python3.11 tools/call_names.py --take     36 takes on Modal (tools/.cache/voice/call/)
  python3.11 tools/call_names.py            the ones in USE into gen_boss_voice's takes, and those three lines built
"""
import io
import json
import os
import re
import sys
import unicodedata

import numpy as np
import soundfile

import gen_boss_voice as g

OUT = os.path.join(g.CACHE, 'call')
CALL = g.NATURAL + ('You are %s, a proud Mexican showman, arms open under the night sky, calling an ancient god by name. Native Mexican Spanish. One long, deep, commanding call from the chest, the stressed '
                    'vowel held and rolling, full of awe and power; never shrill, never a yelp.' % g.STAR)
MEET = g.NATURAL + ('You are %s, commanding two gods down out of the sky. ONE unbroken sentence in one breath, no pause anywhere before its last words: "Come down" is an order, then it drives forward, growing, '
                    'straight through "the one who wants my throne", landing hard and menacing on "throne".' % g.STAR)
# line: (text, what the TTS speaks and Whisper hears, how, the first and last words kept)
TAKE = {'p4_quetzal': ('¡Ven a mí, gran Quetzalcóatl! Mmm.', 'Spanish', 'es', CALL, 'quetz', 'quetz'), 'p4_kukul': ('¡Ven a mí, gran Kukulcán! Mmm.', 'Spanish', 'es', CALL, 'kukul', 'kukul'),
        'p4_meet': ('Come DOWN and meet the one who wants MY throne!' + g.PAD, 'English', 'en', MEET, 'come', 'throne')}
# heard right, in one piece, deep, and falling at the end
USE = {'p4_quetzal': 3, 'p4_kukul': 1, 'p4_meet': 0}


def plain(w):
    return re.sub('[^a-z]', '', unicodedata.normalize('NFD', w.lower()).encode('ascii', 'ignore').decode())


def take(n=12):
    if g.MODAL_PROFILE:
        os.environ['MODAL_PROFILE'] = g.MODAL_PROFILE
    import modal
    import voice_modal
    os.makedirs(OUT, exist_ok=True)
    batch = [dict(id=k, text=v[0], ref='loud', language=v[1], stt=v[2], instruct=v[3], gen={'temperature': 0.85}) for k, v in TAKE.items()]
    with modal.enable_output(), voice_modal.app.run():
        done = voice_modal.clone.remote(dict(g.references(), loud=g.loud_reference()), batch, n)
    for line, takes in done.items():
        for k, q in enumerate(takes):
            with open('%s/%s_%d.wav' % (OUT, line, k), 'wb') as f:
                f.write(q.pop('wav'))
        json.dump(takes, open('%s/%s.json' % (OUT, line), 'w'), indent=1, ensure_ascii=False)


def cut(line, k):
    """From the quiet before the first word kept to where the last has died away."""
    y, sr = soundfile.read('%s/%s_%d.wav' % (OUT, line, k), dtype='float32')
    words = [w for w in json.load(open('%s/%s.json' % (OUT, line)))[k]['words'] if plain(w[0])]
    first, last = TAKE[line][4:]
    a = next(w for w in words if plain(w[0]).startswith(first))[1]
    b = [w for w in words if plain(w[0]).startswith(last)][-1][2]
    n = int(.008 * sr)
    e = np.sqrt(np.convolve(y * y, np.ones(n) / n, 'same'))
    # (its k: where the mouth shuts for it. Whisper has a name begin on the "gran" before it, a fifth of a second early: checked on a spectrogram, and by having the cut heard again)
    lo, hi = (int((a + .05) * sr), int((a + .30) * sr)) if first == last else (max(0, int((a - .09) * sr)), int((a + .10) * sr))
    i = lo + int(np.argmin(e[lo:hi]))
    j, floor = int(b * sr), e[i:int(b * sr)].max() * .02
    while j < len(y) - n and e[j] > floor and j < (b + .7) * sr:
        j += n
    out = y[i:j].copy()
    f = int(.03 * sr)
    out[-f:] *= np.linspace(1, 0, f)
    return np.concatenate([np.zeros(int(.03 * sr), np.float32), out]), sr


def main():
    if '--take' in sys.argv:
        return take()
    meta = json.load(open(g.meta_path(), encoding='utf-8'))
    for line, k in USE.items():
        y, sr = cut(line, k)
        part = line + '.0'
        soundfile.write(g.take_path(part, 0), y, sr, subtype='PCM_16')
        meta[part] = dict(g.signature(part), takes=[{'heard': g.LINES[line][0], 'seconds': len(y) / sr, 'sim': None, 'words': []}])
        print(line, round(len(y) / sr, 2))
    g.FRESH = set(g.FRESH) | set(USE)
    g.build(meta, only=set(USE))


if __name__ == '__main__':
    main()
