#!/usr/bin/env python3
"""The finale's bosses (docs/FINALE.md §13): NEW lines only, never a recording from the game (the user, 2026-12-21), each cloned in the
boss's own Groid World voice from that voice's shipped lines (GroidCinematics/GroidWorld: they already carry its pitch and its hall, so
the takes get only a level), on Modal (tools/voice_modal.py, one container).

  python3.11 tools/gen_cast_voice.py [--takes a,b] [--build a,b]     (no names: every line; both steps by default)
      -> sounds/voice/cast/<line>.ogg, voice/cast.json {line: seconds}, sounds.json voice.cast.<line>, lang speech.papon.cast.<line>

The clone stops inside its last syllable, so every line is spoken with " Hmm." after it and cut in the quiet before it (Groid World's
cut_pad). GROID_WORLD points at the GroidWorld folder when it is not beside this repo.
"""
import argparse
import io
import json
import os
import sys

import numpy as np
import soundfile as sf

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
ASSETS = os.path.join(ROOT, 'src/main/resources/assets/papon')
GROID = os.environ.get('GROID_WORLD', os.path.join(ROOT, '../GroidCinematics/GroidWorld'))
CACHE = os.path.join(ROOT, 'tools/.cache/cast_voice')
PAD, TAKES, LUFS = ' Hmm.', 10, -17.0
# line: (boss, text, how, the shipped lines cloned from)
LINES = {
    'ignis_changed': ('ignis', "You haven't changed, have you?",
                      'Speak as an old king of fire greeting a former enemy at a bar: vast, deep and slow, but warm and amused, a low chuckle '
                      'behind the words, no menace at all, the last words a fond, rising question.', ('b_idle2', 'death_quiet', 'b_kill3')),
    'ignis_laugh': ('ignis', 'Ha! Ha, ha, ha, ha!',
                    'Laugh out loud as a huge old king of fire at a bar with an old friend: a deep, booming, delighted belly laugh, warm, rolling '
                    'on and on, no menace.', ('b_idle2', 'b_kill3', 'b_kill1')),
    'helvar_noted': ('helvar', 'Noted.', 'Say it as a grave, precise clerk who has just won an arm wrestle and is writing it down: flat, dry, '
                     'satisfied, no emotion at all.', ('hold', 'entered', 'farmer')),
    'enforcer_benchmark': ('hadean', 'I am the benchmark.', 'Say it as a gigantic armoured guard working the height chart at a fairground, with complete dignity: deep, slow, '
                           'immensely serious and quietly proud of the job.', ('wake_broke', 'wake_held', 'wake_hold')),
    'enforcer_yeah': ('hadean', 'Yeah.', 'Say it as a gigantic guard at a support group, finally admitting it: low, small, sad, a sigh in it.',
                      ('end_weight', 'wake_kept', 'wake_hold')),
    'helvar_lamp': ('helvar', 'Was that lamp always there?', 'Say it as a grave, precise clerk who has just looked up from his ledger: slow, flat, suspicious, '
                    'a small rising question at the end.', ('hold', 'entered', 'farmer')),
    'helvar_eight': ('helvar', 'I got him eight times. In three minutes.', 'Say it as a grave clerk boasting to the person beside him, enormously pleased and trying not to show it: '
                     'dry, slow, savouring every word.', ('hold', 'entered', 'farmer')),
    'azazel_like': ('azazel', 'I actually like this song.', 'Say it as an ancient proud god caught tapping his foot: low, reluctant, a little embarrassed, honest.',
                    ('b_idle1', 'b_idle3', 'b_hurt3')),
    'paimon_pass': ('paimon', 'None shall pass.', 'Say it as a grand undying guardian who has just been knocked to dust by a bottle cork and is pretending it did not happen: '
                    'stiff, wounded dignity, slow.', ('a_come', 's_name', 'r_shadow')),
    'scylla_shh': ('scylla', 'Shh. It is sleeping.', 'Whisper it, urgently and softly, as someone who has just got a very large baby to sleep.', ('end_sea', 'wake_paid', 'deep_no')),
    'maledictus_banger': ('maledictus', 'Banger.', 'Say it as a frozen ancient warrior nodding slowly at a rock concert: deep, solemn, total approval.',
                          ('b_hurt2', 'b_idle1', 'mal_cold')),
    # (2026-12-22, the user: "more bosses with voice lines because its more fun", "have them all reunite, like the scene with papon and ignis")
    'orion_seat': ('paladin', 'Is this seat taken?', 'Say it as a weary old knight with two drinks in his hands, stopping at the table of the man who once cursed him: calm, dry, kind, a small smile in it.',
                   ('o_warden', 'f_thanks', 'f_rest')),
    'helvar_apology': ('helvar', 'I owe you an apology.', 'Say it as a grave, proud old clerk to a man he wronged long ago: slow, stiff, quiet, very hard for him to say, and sincere.', ('hold', 'entered', 'farmer')),
    'orion_drink': ('paladin', 'You owe me a drink.', 'Say it as a weary old knight forgiving someone over a table: warm, dry, amused, easy.', ('o_warden', 'f_thanks', 'f_rest')),
    'helvar_nine': ('helvar', 'Nine. I counted.', 'Say it as a grave clerk raising his glass to an old opponent across a room: dry, slow, respectful, quietly fond.', ('hold', 'entered', 'farmer')),
    'maledictus_buried': ('maledictus', 'I buried him twice. He came back.', 'Say it as a frozen ancient warrior telling the person beside him about an old rival on the stage: deep, solemn, impressed, fond.',
                          ('b_hurt2', 'b_idle1', 'mal_cold')),
    'enforcer_three': ('hadean', 'Best of three?', 'Say it as a gigantic guard lying flat on his face in a broken table after losing an arm wrestle: muffled dignity, hopeful, a rising question.',
                       ('wake_broke', 'wake_held', 'wake_hold')),
    'enforcer_gate': ('hadean', 'My king. The gate held.', 'Say it as a loyal old guard who has finally found his king again after ten thousand years: low, deep, full of feeling, close to tears, proud.',
                      ('wake_king', 'end_gate', 'wake_oath')),
    'ignis_doubt': ('ignis', 'I never doubted it, old friend.', 'Say it as an old king of fire to his most loyal guard after ten thousand years apart: deep, very warm, gentle, moved.', ('b_idle2', 'death_quiet', 'b_kill3')),
    'ignis_box': ('ignis', 'And YOU. You locked me in a box.', 'Say it as an old king of fire at a party turning to the man who once imprisoned him: deep, slow, mock stern, amused underneath.', ('b_idle2', 'death_quiet', 'b_kill3')),
    'helvar_box': ('helvar', 'It was a very good box.', 'Say it as a grave, precise clerk defending his work to the king he once imprisoned: small pause, dry, awkward, completely serious.', ('hold', 'entered', 'farmer')),
    'harbinger_scan': ('harbinger', 'Scanning. Threat level: maximum.', 'A war machine reading out what it sees: flat, metallic, commanding, precise.', ('scan', 'threat', 'annihilate')),
    'obliterator_hug': ('obliterator', "Would you like a hug?", 'A vast, terrifying machine asking another machine for a hug: slow, very deep, shy, a small rising question.', ('free_see', 'free_mark', 'door_doom')),
    'helvar_again': ('helvar', 'Not these two again.', 'Say it as a grave, tired clerk whose evening has been interrupted: flat, weary, '
                     'unimpressed, slow, a sigh in the voice.', ('hold', 'entered', 'farmer')),
    'helvar_paid': ('helvar', 'Paid in full.', 'Say it as a grave clerk closing his book for good: slow, quiet, final, a little warmth he '
                    'would never admit to.', ('hold', 'entered', 'farmer')),
    'harbinger_smile': ('harbinger', 'Hold still. Smile.', 'A war machine taking a photograph: flat, metallic, commanding, two short orders.',
                        ('scan', 'threat', 'annihilate')),
    'obliterator_ready': ('obliterator', 'Ready or not. Here I come.', 'A vast machine playing hide and seek with complete seriousness: slow, deep, '
                          'cold, each word a verdict.', ('free_see', 'free_mark', 'door_doom')),
}


def reference(boss, lines, text_of):
    parts, sr = [], None
    for l in lines:
        y, sr = sf.read(os.path.join(GROID, 'src/main/resources/assets/groidcinematics/sounds/voice', boss, l + '.ogg'), dtype='float32')
        y = y.mean(1) if y.ndim > 1 else y
        parts += [y, np.zeros(int(0.35 * sr), np.float32)]
    buf = io.BytesIO()
    sf.write(buf, np.concatenate(parts), sr, format='WAV', subtype='PCM_16')
    return [buf.getvalue(), ' '.join(text_of[boss][l] for l in lines)]


def hall(y, sr, seconds=1.6, wet=0.22):
    """The hall let ring out: cutting the pad off cuts his echo dead with it, so a tail of the same kind of room is put back."""
    n = int(seconds * sr)
    rng = np.random.default_rng(7)
    ir = rng.normal(size=n) * np.exp(-5.5 * np.arange(n) / n)
    ir = np.convolve(ir, np.ones(9) / 9, mode='same')                     # a dark stone room: no hiss in the tail
    ir /= np.sqrt((ir ** 2).sum())
    dry = np.concatenate([y, np.zeros(n)])
    size = len(dry) + n
    out = dry + wet * np.fft.irfft(np.fft.rfft(dry, size) * np.fft.rfft(ir, size), size)[:len(dry)]
    f = int(0.5 * n)
    out[-f:] *= np.linspace(1, 0, f) ** 2
    return out.astype(np.float32)


def take(names, G):
    import modal
    import voice_modal
    refs = {n: reference(LINES[n][0], LINES[n][3], G.LINES) for n in names}
    batch = [{'id': n, 'text': LINES[n][1] + PAD, 'ref': n, 'instruct': LINES[n][2], 'gen': {'temperature': 0.9, 'max_new_tokens': 400}} for n in names]
    with modal.enable_output(), voice_modal.app.run():
        done = voice_modal.clone.remote(refs, batch, TAKES)
    for n, takes in done.items():
        d = os.path.join(CACHE, n)
        os.makedirs(d, exist_ok=True)
        for k, t in enumerate(takes):
            open(os.path.join(d, '%d.wav' % k), 'wb').write(t.pop('wav'))
        json.dump(takes, open(os.path.join(d, 'takes.json'), 'w'), indent=1)


# lines whose voice rings on into the pad: no silence between them, but a clear low (rung)
RINGS = {'ignis_doubt', 'obliterator_hug'}


def rung(y, sr, words, n):
    """Cut at the lowest level between 0.18 s after the line's last word and the pad, faded over 120 ms; None unless it has fallen 20 dB under the line."""
    if len(words) < n:
        return None
    a = int((words[n - 1][2] + 0.18) * sr)
    b = int((words[n][1] if len(words) > n else min(len(y) / sr, words[n - 1][2] + 0.75)) * sr)
    h = int(0.02 * sr)
    if b - a < 3 * h:
        return None
    level = [float(np.sqrt(np.mean(y[i:i + h] ** 2))) for i in range(a, b - h, h // 2)]
    k = int(np.argmin(level))
    if level[k] > 0.1 * float(np.sqrt(np.mean(y[:a] ** 2))) * 1.6:
        return None
    out = y[:a + k * (h // 2) + h].copy()
    f = min(len(out), int(0.12 * sr))
    out[-f:] *= np.linspace(1, 0, f) ** 2
    return out


def build(names, G):
    path = os.path.join(ASSETS, 'voice/cast.json')
    lengths = json.load(open(path)) if os.path.exists(path) else {}
    sys.path.insert(0, os.path.join(ROOT, 'tools'))
    from geo_util import read_sounds, write_sounds
    sounds = read_sounds()
    for n in names:
        boss, text = LINES[n][:2]
        want = G.norm_words(text)
        best = None
        for k, t in enumerate(json.load(open(os.path.join(CACHE, n, 'takes.json')))):
            y, sr = sf.read(os.path.join(CACHE, n, '%d.wav' % k), dtype='float32')
            heard = G.norm_words(t['heard'])[:len(want)]
            if n.endswith('_laugh'):                              # a laugh has no words to match: every "ha" heard, up to the pad's "hmm"
                heard = [w for w in G.norm_words(t['heard']) if w in ('ha', 'haha', 'ah')]
                want = heard if len(heard) >= 3 else ['ha'] * 3
            cut = G.cut_pad(y, sr, t['words'], len(want))
            if cut is None and n in RINGS:
                cut = rung(y, sr, t['words'], len(want))
            good = heard == want and cut is not None
            print('%s %d sim %.3f conf %.2f %s | %s' % (n, k, t['sim'] or 0, t['conf'], 'ok' if good else 'cut' if heard == want else 'words', t['heard']))
            if good and (best is None or t['sim'] + 0.15 * t['conf'] > best[0]):
                best = (t['sim'] + 0.15 * t['conf'], k, cut, sr)
        if best is None:
            raise SystemExit(n + ': no usable take')
        _, k, y, sr = best
        y = G.trim(G.ring_out(y, sr), sr)
        said = G.speech_ticks_sr(y, sr) / 20
        y = G.loud(hall(y, sr), sr, LUFS)
        out = os.path.join(ASSETS, 'sounds/voice/cast', n + '.ogg')
        sf.write(out, y, sr, format='OGG', subtype='VORBIS')
        lengths[n] = round(said, 2)
        sounds['voice.cast.' + n] = {'sounds': [{'name': 'papon:voice/cast/' + n}]}
        print('%s: take %d, %.2f s' % (n, k, lengths[n]))
    json.dump(lengths, open(path, 'w'), separators=(',', ':'), sort_keys=True)
    write_sounds(sounds)


if __name__ == '__main__':
    ap = argparse.ArgumentParser()
    ap.add_argument('--takes')
    ap.add_argument('--build')
    a = ap.parse_args()
    sys.path.insert(0, os.path.join(GROID, 'tools'))
    import gen_voice as G
    sys.path.insert(0, os.path.join(ROOT, 'tools'))
    sys.modules.pop('voice_modal', None)
    every = not a.takes and not a.build
    if a.takes or every:
        take(a.takes.split(',') if a.takes else list(LINES), G)
    build((a.build or a.takes).split(',') if not every else list(LINES), G)
