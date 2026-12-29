#!/usr/bin/env python3
"""The finale's bosses (docs/FINALE_HANDOFF.md §0, note 14): NEW lines only, never a recording from the game (the user, 2026-12-21), each
in the boss's own Groid World voice, on Modal (tools/voice_modal.py, one container). (2026-12-22, the user: "for all of the spoken
bosses, get rid of their sfx like reverb or delay and stuff, just have them talk") No effect is put on any of them, and none is cloned (takes cloned from clean references are marked 'clean'):

  clone  the voice from a recording with nothing on it (RAW: the Enforcer, Paimon), from lines Groid World ships without treatment (Azazel, the
         Paladin's f_, Helvar's w_), or, where every shipped line is treated (TREATED), from those with the treatment taken off again
         (unroom, voice_clean). The cleaned files stay in tools/.cache/cast_voice/refs/.
  design the Obliterator: Groid World's description of his voice, spoken plainly, with none of its vocoder, echo or hall.
  say    the Harbinger: macOS Fred's words on one steady note, the one he has in the game (spoken).

  python3.11 tools/gen_cast_voice.py --takes all|a,b [--papon c,d]   TAKES takes of these lines (and of Papon's own: gen_boss_voice),
                                                                     in one container; --more adds to the takes there are
  python3.11 tools/gen_cast_voice.py --build all|a,b                 from the cached takes
      -> sounds/voice/cast/<line>.ogg, voice/cast.json {line: seconds}, sounds.json voice.cast.<line>, lang speech.papon.cast.<line>
  python3.11 tools/gen_cast_voice.py --prune                         takes out every built line that is no longer in LINES
  python3.11 tools/gen_cast_voice.py --refs                          only the cleaned references (no GPU)

The clone stops inside its last syllable, so every line is spoken with " Hmm." after it and cut in the quiet before it (Groid World's
cut_pad). GROID_WORLD points at the GroidWorld folder when it is not beside this repo.
"""
import argparse
import glob
import io
import json
import os
import re
import sys

import numpy as np
import soundfile as sf

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
ASSETS = os.path.join(ROOT, 'src/main/resources/assets/papon')
GROID = os.environ.get('GROID_WORLD', os.path.join(ROOT, '../GroidCinematics/GroidWorld'))
CACHE = os.path.join(ROOT, 'tools/.cache/cast_voice')
PAD, TAKES, LUFS = ' Hmm.', 4, -17.0
LOCAL = False                             # --local: no Modal
# line: (boss, text, how it is said; for the synthesizer, the text as it is given it)
LINES = {
    'orion_seat': ('paladin', 'Is this seat taken?',
        'Say it as a weary old knight with two drinks in his hands, stopping at the table of the man who once cursed him: calm, dry, kind, a small smile in it.'),
    'helvar_apology': ('helvar', 'I owe you an apology.',
        'Say it as a grave, proud old clerk to a man he wronged long ago: slow, stiff, quiet, very hard for him to say, and sincere.'),
    'orion_drink': ('paladin', 'You owe me a drink.',
        'Say it as a weary old knight forgiving someone over a table: warm, dry, amused, easy.'),
    'enforcer_yeah': ('hadean', 'Yeah.',
        'Say it as a gigantic guard at a support group, finally admitting it: low, small, sad, a sigh in it.'),
    'harbinger_laser': ('harbinger', 'Nice laser.',
        '[[rate 130]] Nice laser.'),
    'obliterator_bombs': ('obliterator', 'Thank you. Cool bombs.',
        'Completely sincere: a flat, courteous thank you, a pause, then a compliment from one machine to another.'),
    'harbinger_cup': ('harbinger', 'That IS impressive.',
        '[[rate 135]] That is [[slnc 60]] impressive.'),
    'harbinger_scan': ('harbinger', 'Scanning. Threat level: maximum.',
        '[[rate 195]] Scanning. [[slnc 250]] Threat level: [[slnc 120]] maximum.'),
    'helvar_lamp': ('helvar', 'Was that lamp always there?',
        'Say it as a grave, precise clerk who has just looked up from his ledger: slow, flat, suspicious, a small rising question at the end.'),
    'azazel_like': ('azazel', 'I actually like this song.',
        'Say it as an ancient, proud god standing in the middle of a dancing crowd, who has just noticed that he is enjoying himself: sincere, soft, unhurried, a little surprised at himself, no mockery at all.'),
    'paimon_notbad': ('paimon', "Yeah. It's not too bad.",
        'Say it as a grand old guardian standing beside his master at a concert and conceding a point: flat, dry, casual, a short nod in the voice, a pause after the first word.'),
    'enforcer_three': ('hadean', 'Best of three?',
        'Say it as a gigantic guard sitting in the pieces of a table after losing an arm wrestle: wounded dignity, hopeful, a rising question.'),
    'ignis_changed': ('ignis', "You haven't changed, have you?",
        'Speak as an old king of fire greeting a former enemy at a bar: vast, deep and slow, but warm and amused, a low chuckle behind the words, no menace at all, the last words a fond, rising question.'),
    'ignis_laugh': ('ignis', 'Ha! Ha, ha, ha, ha!',
        'Laugh out loud as a huge old king of fire at a bar with an old friend: a deep, booming, delighted belly laugh, warm, rolling on and on, no menace.'),
    'ignis_doubt': ('ignis', 'I never doubted it, old friend.',
        'Say it as an old king of fire to his most loyal guard after ten thousand years apart: deep, very warm, gentle, moved.'),
    'enforcer_gate': ('hadean', 'My king. The gate held.',
        'Say it as a loyal old guard who has finally found his king again after ten thousand years: low, deep, full of feeling, close to tears, proud.'),
    'ignis_box': ('ignis', 'And YOU. You locked me in a box.',
        'Say it as an old king of fire at a party turning to the man who once imprisoned him: deep, slow, mock stern, amused underneath.'),
    'helvar_box': ('helvar', 'And your throne is VERY uncomfortable.',
        'Say it as a grave, precise clerk answering the king he once imprisoned with a complaint of his own: deadpan, dry, completely serious, weight on "very", the pitch falling to the end.'),
    # (2026-12-22, draft 5) a guard with nothing left to guard; the tab
    'maledictus_gone': ('maledictus', 'The prison is GONE.',
        'Say it as a frozen ancient warrior king whose old prison guard still will not leave him alone at a party: exasperated, slow, every word pressed out, weight on "gone", the pitch falling.'),
    'maledictus_unpaid': ('maledictus', "You don't even get PAID.",
        'Say it as a frozen ancient warrior king trying to reason with a stubborn guard: tired, baffled, a little pleading, weight on "paid", the pitch falling.'),
    'helvar_howmuch': ('helvar', 'How much per drink?',
        'Say it as a grave, proud old clerk at a bar who has never bought a drink before: careful, puzzled, polite, a rising question.'),
    'helvar_soulpay': ('helvar', 'Do you take soul pay?',
        'Say it as a grave, proud old clerk asking a bartender whether a rather unusual card is accepted: hopeful, completely serious, a rising question.'),
    'harbinger_whoops': ('harbinger', 'Whoops. Wrong setting.',
        '[[rate 150]] Whoops. [[slnc 250]] Wrong setting.'),
    'maledictus_banger': ('maledictus', 'Banger.',
        'Say it as a frozen ancient warrior nodding slowly at a rock concert: deep, solemn, total approval.'),
    'helvar_paid': ('helvar', 'Paid in full.',
        'Say it as a grave clerk closing his book for good: slow, quiet, final, a little warmth he would never admit to.'),
    'harbinger_smile': ('harbinger', 'Hold still. Smile.',
        '[[rate 140]] Hold still. [[slnc 250]] Smile.'),
}
# the bubble's text where it is not the line's
SUBTITLES = {'harbinger_laser': '...Nice laser.', 'harbinger_cup': '...That IS impressive.', 'maledictus_unpaid': "...You don't even get PAID."}
# takes chosen over the automatic pick: line -> take
PICKED = {'helvar_apology': 6, 'helvar_paid': 2}          # (of the takes there were before CLEAN ones)
# (line, take): where it is cut (or the span kept), in seconds, when Whisper's word times are too far off to find the quiet before the pad
CUT = {('helvar_apology', 6): 2.30}
# what the clone is given to say where the written line reads badly: a run of "ha, ha, ha" came out as four slow separate shouts
SPOKEN = {'ignis_laugh': 'Hahahahaha! Ahahahaha!', 'helvar_box': 'And your throne is very uncomfortable.', 'maledictus_gone': 'The prison is gone.', 'maledictus_unpaid': "You don't even get paid."}
# said before the line and cut off again: a lone "Per soul." lost its P ("Her soul", "A soul", "Personal")
LEAD = {}
# each voice's speaking pitch (Hz, the median of its references): a take pitched well over it is another man
HZ = {'maledictus': 120, 'azazel': 102, 'helvar': 93, 'paladin': 103, 'ignis': 74, 'hadean': 91, 'paimon': 69, 'obliterator': 66}

# boss: the shipped lines his voice is cloned from
REFS = {
    'azazel': ('phase2_a', 'phase2_b', 'b_idle1', 'knight'), 'helvar': ('w_page', 'w_wisps', 'w_allow'),
    'paladin': ('f_thanks', 'f_rest', 'f_name', 'f_knights'), 'ignis': ('death_quiet', 'death_thanks', 'b_kill2'),
    'maledictus': ('mal_end2', 'mal_debt', 'mal_end1'), 'hadean': ('wake_sanctum', 'wake_nights', 'end_gate'),
    'paimon': ('s_call', 's_name', 'p_gear'), 'obliterator': ('free_thanks', 'free_see'),
}
# boss: (the recording his voice was first cloned from, with nothing on it, kept in tools/.cache/cast_voice/raw; [(from, to, words)]). Better than any shipped line: used where there is one
RAW = {
    'hadean': ('yura.wav', [(65.85, 71.4, 'There are other tarnished, like me, who hunt the bloody fingers.'), (71.5, 75.95, 'If a bloody finger threatens you, use this ring.'),
                            (76.0, 81.6, 'If fortune takes your side, a hunter will come to your aid.')]),
    'paimon': ('dung.wav', [(16.2, 25.6, 'Apparently not. You are but a lamb, a stranger to defilement, ignorant of your own ignorance.'),
                            (26.1, 30.76, "You no longer interest me. I've been long without peace.")]),
}
# (2026-12-28, the user: "we just want the voice recordings no post processing") the rest were shipped shifted down, with a copy an octave under, driven, in a hall, and the clones had all of it in them:
# taken off again (voice_clean), his pitch looked for between these (Hz). Helvar's are as the clone made them, but the recording it had was made in a hall: only that comes off
TREATED = {'ignis': (58, 170), 'maledictus': (58, 240)}
HALL = {'ignis', 'maledictus', 'helvar'}
SAY, DESIGN = {'harbinger': ('Daniel', 165, 37)}, {'obliterator'}        # voice, words a minute, pitch base (37: 75 Hz, his in the game)


def unroom(y, sr, v, G):
    """A line of Groid World's without its hall: treat_clone mixes (1 - wet) of the voice with wet of it through impulse_sr, brought to the
    voice's peak, then limits softly. The limit is undone, the reverb's gain found by iteration, and the mix divided out."""
    top, knee = v['ceiling'], 0.8 * v['ceiling']
    a = np.abs(y)
    y = np.where(a > knee, np.sign(y) * (knee + (top - knee) * np.arctanh(np.clip((a - knee) / (top - knee), 0, 0.995))), y)
    seconds, wet = v['room']
    n = len(y)
    size = 1 << int(np.ceil(np.log2(4 * n)))
    Y, room = np.fft.rfft(y, size), np.fft.rfft(G.impulse_sr(seconds, sr), size)
    x = y
    for _ in range(30):
        rev = np.fft.irfft(np.fft.rfft(x, size) * room, size)[:n]
        x = np.fft.irfft(Y / (1 - wet + wet * np.abs(x).max() / np.abs(rev).max() * room), size)[:n]
    return x[:n - int(seconds * sr)]


def hush(y, sr, floor=-28.0):
    """What is left of a room in the pauses, turned down (and the ends trimmed): two dB for each dB a moment is under `floor` below the loud ones."""
    h = int(0.02 * sr)
    db = 20 * np.log10(np.sqrt(np.convolve(y * y, np.ones(h) / h, mode='same')) + 1e-9)
    db -= np.percentile(db, 95)
    gain = np.clip(2.0 * (db - floor), -40, 0)
    s = int(0.03 * sr)
    out = y * 10 ** (np.convolve(gain, np.ones(s) / s, mode='same') / 20)
    voiced = np.where(db > floor)[0]
    out = out[max(0, voiced[0] - int(0.05 * sr)):voiced[-1] + int(0.12 * sr)]
    f = int(0.02 * sr)
    out[:f] *= np.linspace(0, 1, f)
    out[-f:] *= np.linspace(1, 0, f)
    return out


def shipped(boss, line):
    y, sr = sf.read(os.path.join(GROID, 'src/main/resources/assets/groidcinematics/sounds/voice', boss, line + '.ogg'), dtype='float64')
    return (y.mean(1) if y.ndim > 1 else y), sr


def wav(parts, sr):
    buf = io.BytesIO()
    sf.write(buf, np.concatenate(parts), sr, format='WAV', subtype='PCM_16')
    return buf.getvalue()


def reference(boss, G):
    """[wav bytes, transcript]: his lines strung together with a breath between them, dry."""
    import voice_clean as V
    parts, words = [], []
    os.makedirs(os.path.join(CACHE, 'refs'), exist_ok=True)
    if boss in RAW:
        name, cuts = RAW[boss]
        whole, sr = sf.read(os.path.join(CACHE, 'raw', name), dtype='float64')
        lines = [('raw%d' % i, whole[int(a * sr):int(b * sr)], w) for i, (a, b, w) in enumerate(cuts)]
    else:
        lines = [(l, None, G.LINES[boss][l]) for l in REFS[boss]]
    for l, y, w in lines:
        if y is None:
            y, sr = shipped(boss, l)
        if boss in TREATED:
            v, (lo, hi) = G.VOICES[boss], TREATED[boss]
            import librosa
            y = V.unsub(V.shelf(V.undrive(unroom(y, sr, v, G), v['drive']), sr), sr, lo, hi)
            y = librosa.effects.pitch_shift(y, sr=sr, n_steps=-v['pitch'])
        if boss in HALL:
            y = hush(V.wpe(y, sr), sr, -30.0)
        y = y / np.abs(y).max() * 0.7
        sf.write(os.path.join(CACHE, 'refs', '%s_%s.wav' % (boss, l)), y, sr, subtype='PCM_16')
        parts += [y, np.zeros(int(0.35 * sr))]
        words.append(w)
    return [wav(parts, sr), ' '.join(words)]


def batch_of(names, G, more):
    batch, have = [], {}
    for n in names:
        boss, text, how = LINES[n]
        path = os.path.join(CACHE, n, 'takes.json')
        have[n] = json.load(open(path)) if more and os.path.exists(path) else []
        b = {'id': n, 'text': LEAD.get(n, '') + SPOKEN.get(n, text).lstrip('. ' if n in LEAD else '') + PAD, 'ref': boss, 'instruct': how, 'seed0': len(have[n]), 'gen': {'temperature': 0.9, 'max_new_tokens': 400}}
        if boss in DESIGN:
            b.update(design=True, instruct=G.MACHINE.replace('resonant and metallic', 'close and dry, no echo') + how, gen={'temperature': 0.85})
        batch.append(b)
    return batch, have


def keep(done, have):
    for n in have:
        d = os.path.join(CACHE, n)
        os.makedirs(d, exist_ok=True)
        if not have[n]:
            for old in glob.glob(os.path.join(d, '*.wav')):
                os.remove(old)
        for k, t in enumerate(done[n], start=len(have[n])):
            with open(os.path.join(d, '%d.wav' % k), 'wb') as f:
                f.write(t.pop('wav'))
            have[n].append(dict(t, clean=True))
        json.dump(have[n], open(os.path.join(d, 'takes.json'), 'w'), indent=1)


def checked(names):
    """Recordings for Whisper and the speaker comparison: these built lines (Papon's too), and the bosses' shipped lines as they are."""
    clips = {}
    for n in names:
        if os.path.exists(n):
            with open(n, 'rb') as f:
                clips[os.path.basename(n)] = f.read()
            continue
        with open(os.path.join(ASSETS, 'sounds/voice', 'cast' if n in LINES else 'boss2', n + '.ogg'), 'rb') as f:
            clips[n] = f.read()
    for boss, lines in REFS.items():
        parts = [shipped(boss, l) for l in lines]
        clips['shipped:' + boss] = wav([y / np.abs(y).max() * 0.7 for y, _ in parts], parts[0][1])
    return clips


def take(names, G, papon=(), more=False, clips=None, loud=(), each=TAKES):
    """Every line in one container: the bosses', and Papon's (half his takes from each of his two references). clips: {id: audio bytes}
    heard and compared with every reference; written to tools/.cache/cast_voice/clips.json."""
    import modal
    import voice_modal
    names = [n for n in names if LINES[n][0] not in SAY]
    batch, have = batch_of(names, G, more)
    refs = {b: reference(b, G) for b in (REFS if clips else {LINES[n][0] for n in names})}
    if papon:
        import gen_boss_voice as P
        meta, his, lines = P.batch_of(papon, more, loud)
        batch += [dict(b, takes=each // 2) for b in lines]
    if papon or clips:
        import gen_boss_voice as P
        refs.update(P.references())
        if loud:
            refs['loud'] = P.loud_reference()
    if LOCAL:
        import voice_local                                    # this Mac's own graphics card (its docstring: the venv)
        voice_local.BAR[0] = type('Bar', (), {'update': lambda self: None})()
        done = voice_local.local()(refs, batch, each, clips)
    else:
        with modal.enable_output(), voice_modal.app.run():
            done = voice_modal.clone.remote(refs, batch, each, clips)
    if clips:
        json.dump(done.pop('#clips'), open(os.path.join(CACHE, 'clips.json'), 'w'), indent=1)
    keep({n: done.pop(n) for n in names}, have)
    if papon:
        os.makedirs(os.path.join(P.CACHE, 'takes'), exist_ok=True)
        P.keep(done, meta, his)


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


MACHINE = 80.0                            # the one note he has, Hz (his in the game)


def spoken(n, G):
    """The Harbinger. Zarvox sings a chord whose notes come and go with the vowels, so his last word went up every time (2026-12-22, the user: "it needs to sound robotic so just dont do that"): only the
    shape of the words is the synthesizer's (a clear one's: Fred mumbles); the voice under them is one steady buzz, the same note from the first sound to the last, with hiss for the consonants."""
    from scipy.signal import istft, stft
    voice, rate, base = SAY[LINES[n][0]]
    path = os.path.join(CACHE, n + '.wav')
    os.makedirs(CACHE, exist_ok=True)
    G.tts_say('[[pbas %d]] [[pmod 0]] %s' % (base, LINES[n][2]), voice, rate, path)
    y, sr = sf.read(path, dtype='float32')
    import librosa
    y, sr = librosa.resample(y if y.ndim == 1 else y.mean(1), orig_sr=sr, target_sr=24000), 24000
    t = np.arange(len(y)) / sr
    buzz = sum(k * sum(np.sin(2 * np.pi * f * h * t + h) / h ** 0.5 for h in range(1, int(11000 / f))) for f, k in ((MACHINE, 1.0), (MACHINE * 1.004, 0.55), (MACHINE * 2, 0.5)))
    hiss = np.random.default_rng(4).normal(size=len(y))
    N, hop = 768, 96
    Y, B, H = (np.asarray(stft(x, sr, nperseg=N, noverlap=N - hop)[2]) for x in (y, buzz / np.abs(buzz).max(), hiss))

    def shape(A):
        c = np.fft.irfft(np.log(np.abs(A) + 1e-5), axis=0)
        c[64:-64] = 0
        return np.exp(np.fft.rfft(c, axis=0).real)
    e = shape(Y)
    f = np.arange(e.shape[0]) * sr / N
    p = np.abs(Y) ** 2
    airy = np.clip((p[f > 3000].sum(0) / (p.sum(0) + 1e-9) - 0.35) / 0.3, 0, 1)
    lift = np.interp(f, [0, 1000, 2000, 5000, 12000], [1, 1, 1.5, 1.6, 1.2])[:, None]
    out = istft(e * lift * ((1 - airy) * B / shape(B) + airy * H / shape(H)), sr, nperseg=N, noverlap=N - hop)[1][:len(y)]
    # his s's, t's and k's as they were said: no note in them, and they are what makes words of it
    from scipy.signal import butter, sosfiltfilt
    top = sosfiltfilt(butter(4, 3600, 'high', fs=sr, output='sos'), y)
    out = out / np.sqrt((out ** 2).mean()) + 1.1 * top / np.sqrt((y ** 2).mean())
    gate = np.interp(t, np.arange(p.shape[1]) * hop / sr, np.clip((10 * np.log10(p.sum(0) / p.sum(0).max() + 1e-9) + 48) / 8, 0, 1))
    out = np.tanh(1.6 * out / np.abs(out).max()) * gate
    return out.astype('float32'), sr


def pitch(y, sr):
    """The median pitch of a take, Hz; 0 where the voice is too hoarse to have one."""
    import librosa
    f0 = librosa.pyin(librosa.resample(y, orig_sr=sr, target_sr=12000), fmin=45, fmax=400, sr=12000, frame_length=1024, hop_length=240)[0]
    f0 = f0[~np.isnan(f0)]
    return float(np.median(f0)) if len(f0) > 8 else 0.0


def best_take(n, G):
    lead = len(G.norm_words(LEAD.get(n, '')))
    want = G.norm_words(LEAD.get(n, '') + LINES[n][1])
    best = None
    path = os.path.join(CACHE, n, 'takes.json')
    takes = json.load(open(path))
    for k, t in enumerate(takes):
        y, sr = sf.read(os.path.join(CACHE, n, '%d.wav' % k), dtype='float32')
        heard = G.norm_words(re.sub(r'\bI[. ]?O[. ]?U[.\']?s\b', 'IOUs', t['heard'], flags=re.I))[:len(want)]
        if n.endswith('_laugh'):                              # a laugh has no words to match: every one heard with a "ha" in it, up to the pad's
            heard = []
            for w in G.norm_words(' '.join(w[0] for w in t['words'])):
                if 'ha' not in w and 'ah' not in w:
                    break
                heard.append(w)
            want = heard if ''.join(heard).count('ha') >= 3 else ['ha'] * 3
        cut, how = G.cut_pad(y, sr, t['words'], len(want)), 'ok'
        if (n, k) in CUT and not t.get('clean'):
            a, b = CUT[n, k] if isinstance(CUT[n, k], tuple) else (0, CUT[n, k])
            cut, how = y[int(a * sr):int(b * sr)].copy(), 'hand'
            cut[-int(0.06 * sr):] *= np.linspace(1, 0, int(0.06 * sr)) ** 2
        elif cut is None:
            cut, how = rung(y, sr, t['words'], len(want)), 'rung'
        good = heard == want and cut is not None
        if good and lead and how != 'hand':                                      # from the quietest moment between the lead and the line
            a, b = int(t['words'][lead - 1][1] * sr), int((t['words'][lead][2] - 0.1) * sr)
            h = int(0.03 * sr)
            quiet = min(range(a + (b - a) // 4, b, h // 3), key=lambda i: float(np.sum(cut[i:i + h] ** 2)))
            cut = cut[quiet:].copy()
        if good and 'hz' not in t:
            t['hz'] = pitch(cut, sr)
        high = max(0.0, 12 * np.log2(t['hz'] / HZ[LINES[n][0]]) - 4) if t.get('hz') and LINES[n][0] in HZ else 0.0
        print('%s %d sim %.3f conf %.2f %3d Hz %.2f s %s | %s' % (n, k, t['sim'] or 0, t['conf'], t.get('hz', 0), len(y if cut is None else cut) / sr, how if good else 'cut' if heard == want else 'words', t['heard']))
        score = t['sim'] + 0.15 * t['conf'] - (0.02 if how == 'rung' else 0) - 0.015 * high
        if PICKED.get(n) == k and not t.get('clean'):
            score += 9
        if good and (best is None or score > best[0]):
            best = (score, k, cut, sr)
    json.dump(takes, open(path, 'w'), indent=1)
    return best


def build(names, G):
    path = os.path.join(ASSETS, 'voice/cast.json')
    lengths = json.load(open(path)) if os.path.exists(path) else {}
    from geo_util import read_sounds, write_sounds
    sounds = read_sounds()
    lang_path = os.path.join(ASSETS, 'lang/en_us.json')
    lang = json.load(open(lang_path, encoding='utf-8'))
    missing = []
    for n in names:
        if LINES[n][0] in SAY:
            y, sr = spoken(n, G)
            k = 'say'
        else:
            best = best_take(n, G)
            if best is None:
                missing.append(n)
                continue
            _, k, y, sr = best
        y = G.trim(y, sr)
        said = G.speech_ticks_sr(y, sr) / 20
        y = G.loud(y, sr, LUFS)
        sf.write(os.path.join(ASSETS, 'sounds/voice/cast', n + '.ogg'), y, sr, format='OGG', subtype='VORBIS')
        lengths[n] = round(said, 2)
        sounds['voice.cast.' + n] = {'sounds': [{'name': 'papon:voice/cast/' + n}]}
        if lang.get('speech.papon.cast.' + n, '').lstrip('.') != LINES[n][1].lstrip('.'):            # (else as it is: some were given their dots by hand)
            lang['speech.papon.cast.' + n] = SUBTITLES.get(n, LINES[n][1])
        print('%s: take %s, %.2f s' % (n, k, lengths[n]))
    json.dump(lengths, open(path, 'w'), separators=(',', ':'), sort_keys=True)
    write_sounds(sounds)
    write_lang(lang_path, lang)
    if missing:
        raise SystemExit('no usable take: ' + ','.join(missing))


def write_lang(path, lang):
    with open(path, 'w', newline='\n', encoding='utf-8') as f:
        json.dump(lang, f, indent=2, ensure_ascii=False)
        f.write('\n')


def prune():
    from geo_util import read_sounds, write_sounds
    path, lang_path = os.path.join(ASSETS, 'voice/cast.json'), os.path.join(ASSETS, 'lang/en_us.json')
    lengths, sounds, lang = json.load(open(path)), read_sounds(), json.load(open(lang_path, encoding='utf-8'))
    for n in [n for n in lengths if n not in LINES]:
        print('gone:', n)
        os.remove(os.path.join(ASSETS, 'sounds/voice/cast', n + '.ogg'))
        del lengths[n]
        sounds.pop('voice.cast.' + n, None)
        lang.pop('speech.papon.cast.' + n, None)
    json.dump(lengths, open(path, 'w'), separators=(',', ':'), sort_keys=True)
    write_sounds(sounds)
    write_lang(lang_path, lang)


if __name__ == '__main__':
    ap = argparse.ArgumentParser()
    ap.add_argument('--takes')
    ap.add_argument('--build')
    ap.add_argument('--papon', default='')
    ap.add_argument('--loud', default='', help='which of --papon are roared: cloned from his loudest lines')
    ap.add_argument('--each', type=int, default=TAKES, help='takes of each line (half of them from each of his references for --papon)')
    ap.add_argument('--more', action='store_true')
    ap.add_argument('--check', default='', help='built lines to have heard and compared in the same container (clips.json)')
    ap.add_argument('--prune', action='store_true')
    ap.add_argument('--refs', action='store_true')
    ap.add_argument('--local', action='store_true', help='takes made on this Mac (tools/voice_local.py)')
    a = ap.parse_args()
    LOCAL = a.local
    sys.path.insert(0, os.path.join(GROID, 'tools'))
    import gen_voice as G
    sys.path.insert(0, os.path.join(ROOT, 'tools'))
    sys.modules.pop('voice_modal', None)

    def named(arg):
        return list(LINES) if arg == 'all' else [n for n in arg.split(',') if n]
    if a.refs:
        for b in REFS:
            reference(b, G)
    if a.takes or a.papon or a.check:
        take(named(a.takes or ''), G, [n for n in a.papon.split(',') if n], a.more, checked(named(a.check)) if a.check else None, [n for n in a.loud.split(',') if n], a.each)
    if a.build:
        build(named(a.build), G)
    if a.prune:
        prune()
