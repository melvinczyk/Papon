#!/usr/bin/env python3
"""When each piece of a recorded line comes up in the bottom bar: as he says it and never before (2026-12-25, the user: "the 'he sings' line needs to be held off until he says it, because it gives away
a lot of emotion when you can tell what he is going to say before he does").

  python3.11 tools/captions.py                 every line of his and the band's -> voice/captions.json
  python3.11 tools/captions.py death_begun p5_men   those only (the rest kept)
  python3.11 tools/captions.py --settle             only against the recordings themselves, no listening

A line is cut at its stops and, where he is quiet there, its commas. A piece starts where he is heard to (Whisper's word, put off to the end of the silence before it); the rest of a sentence joins
what is up, a new one takes its place, and a line he has done with goes off if he is a while with the next. {line: [[from, to, text]..]}, seconds of the clip.
Read by client/Captions.java and tools/fight_draw.py."""
import io
import json
import os
import re
import sys
from difflib import SequenceMatcher

import numpy as np
import soundfile

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..')
A = os.path.join(ROOT, 'src/main/resources/assets/papon')
OUT = os.path.join(A, 'voice/captions.json')
QUIET, LINGER, MOST = 0.12, 1.3, 74


def bare(w):
    return re.sub(r'[^\w]', '', w.lower())


def loud(p):
    y, sr = soundfile.read(p)
    y = y if y.ndim == 1 else y.mean(1)
    n = sr // 50
    e = np.sqrt(np.convolve(y * y, np.ones(n) / n, 'same')[::n])
    return e > 0.045 * e.max(), len(y) / sr


def silences(on):
    """[(from, to)] in seconds: a while of nothing, the start of the clip among them."""
    out, a = [], None
    for i, v in enumerate(list(on) + [True]):
        if not v and a is None:
            a = i
        if v and a is not None:
            if (i - a) / 50 >= QUIET or a == 0:
                out.append((a / 50, i / 50))
            a = None
    return out


def pieces(text):
    return [p for p in re.split(r'(?<=[.!?,…])\s+', text.strip()) if bare(p)]


def cut(text, words, on, length):
    ps, quiet = pieces(text), silences(on)
    mine = [(bare(w), i) for i, p in enumerate(ps) for w in p.split() if bare(w)]
    his = [(bare(w['w']), float(w['s']), float(w['e'])) for w in words if bare(w['w'])]
    at = {}
    for m in SequenceMatcher(None, [w for w, _ in mine], [w for w, _, _ in his], autojunk=False).get_matching_blocks():
        for k in range(m.size):
            at[m.a + k] = his[m.b + k]
    starts = []
    for i in range(len(ps)):
        ks = [k for k, (_, j) in enumerate(mine) if j == i]
        hit = next((k for k in ks if k in at), None)
        if hit is None:
            starts.append(None)
            continue
        _, s, e = at[hit]
        gap = [q for q in quiet if s - 0.15 < q[1] <= e]
        starts.append((gap[-1][1] if gap and hit == ks[0] else s, bool(gap) or i == 0))
    out = []                                                                  # [from, quiet before it, text]
    for i, p in enumerate(ps):
        s = starts[i]
        # one that runs straight on from the last, or that nobody heard the start of, comes up with it
        if out and (s is None or not s[1] and (ps[i - 1].endswith(',') or s[0] - out[-1][0] < 0.7)):
            out[-1][1] += ' ' + p
            continue
        out.append([max(0.0, s[0] - 0.04) if s else 0.0, p])
    caps, up = [], ''
    for i, (s, p) in enumerate(out):
        on_ = up and not re.search(r'(?<!\.)[.!?]$', up) and (p[:1].islower() or len(up) + len(p) < 36) and len(up) + 1 + len(p) <= MOST
        if caps:
            done = next((q[0] for q in reversed(quiet) if q[1] <= s + 0.1 and q[0] > caps[-1][0]), s)        # (quiet since this piece came up)
            caps[-1][1] = round(s if on_ else min(s, done + LINGER), 2)
        up = up + ' ' + p if on_ else p
        caps.append([round(s, 2), round(length + 9, 2), up])
    return caps


# what the ear gets wrong: four numbers in one breath, to Whisper; and the one word he holds back
BY_HAND = {'p5_count': [[.64, 1.94, 'Uno...'], [1.94, 3.24, 'Uno... dos...'], [3.24, 4.52, 'Uno... dos... tres...'], [4.52, 14.85, 'Uno... dos... tres... cuatro...']],
           'death_begun': [[0.0, 1.92, 'NO!'], [1.92, 4.44, 'It has already...'], [4.44, 14.33, 'It has already... started.']]}


def settle(caps, on):
    """None of it up while he is still quiet before it (Whisper has a word begin in the silence, at times)."""
    quiet = silences(on)
    for i, c in enumerate(caps):
        to = next((q[1] for q in quiet if q[0] + 0.05 < c[0] + 0.05 < q[1]), None)
        if to is not None and to - 0.04 > c[0]:
            if i and caps[i - 1][1] == c[0]:
                caps[i - 1][1] = round(to - 0.04, 2)
            c[0] = round(to - 0.04, 2)
    return caps


def main():
    sys.path.insert(0, os.path.join(ROOT, 'tools'))
    lang = json.load(open(os.path.join(A, 'lang/en_us.json'), encoding='utf-8'))
    have = json.load(open(OUT, encoding='utf-8')) if os.path.exists(OUT) else {}
    want, todo = {a for a in sys.argv[1:] if a[0] != '-'}, []
    for who in ('boss2', 'band'):
        for line in json.load(open(os.path.join(A, 'voice', who + '.json'), encoding='utf-8'))['lines']:
            text, p = lang.get('speech.papon.%s.%s' % (who, line)), os.path.join(A, 'sounds/voice', who, line + '.ogg')
            if text and os.path.exists(p) and (not want or line in want):
                todo.append((line, text, p, 'es' if who == 'band' and re.search('[¡¿áéíóúñ]', text) else 'en'))
    if '--settle' in sys.argv:                                                # (with nobody listening again)
        return save({**{k: settle(have[k], loud(p)[0]) for k, _, p, _ in todo if k in have}, **BY_HAND}, have)
    import voice_modal as v
    wav = []
    for _, _, p, _ in todo:
        y, sr = soundfile.read(p)
        b = io.BytesIO()
        soundfile.write(b, y, sr, format='WAV')
        wav.append(b.getvalue())
    with v.app.run():
        heard = list(v.transcribe.map(wav, [t[3] for t in todo]))
    for (line, text, p, _), h in zip(todo, heard):
        on, length = loud(p)
        have[line] = settle(cut(text, [w for s in h['segments'] for w in s['words']], on, length), on)
    save(BY_HAND, have)
    print(len(todo), 'lines;', sum(len(c) > 1 for c in have.values()), 'of', len(have), 'in more than one piece')
    for line, *_ in todo:
        if want or line.startswith(('death_', 'p5_')):
            print(line, have[line])


def save(new, have):
    have.update(new)
    have = {k: [c for c in v if c[1] > c[0]] for k, v in have.items()}
    with open(OUT, 'w', encoding='utf-8') as f:
        f.write('{\n' + ',\n'.join('"%s":%s' % (k, json.dumps(c, ensure_ascii=False, separators=(',', ':'))) for k, c in sorted(have.items())) + '\n}\n')


if __name__ == '__main__':
    main()
