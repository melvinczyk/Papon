"""The mariachi band's lines in a cloned voice (2026-10-05, the user: "right before phase 3 the mariachi band has villager
sounds. They should not"): every speech.papon.band.* line but the count (gen_singer_voice.py) cloned from the singer's
reference (tools/src/voice/singer_reference.mp3, gitignored), the members told apart by pitch in game (MariachiEntity).

  python tools/gen_band_voice.py --takes [a,b]   clone TAKES takes of every line (or only those) on Modal
  python tools/gen_band_voice.py                 pick a take per line, write sounds/voice/band/<line>.ogg, voice/band.json
                                                 (the mouth: loudness at 25 Hz) and the sounds.json entries
  python tools/gen_band_voice.py --build a,b     the same for those lines only (the others' files and mouths kept as they are)

The reference's transcript is gen_singer_voice's (--ref there). Needs what gen_singer_voice needs.
"""
import json
import os
import re
import sys

import numpy as np
import soundfile

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
sys.path.insert(0, os.path.join(ROOT, 'tools'))
import gen_singer_voice as sv  # noqa: E402

ASSETS = sv.ASSETS
CACHE = os.path.join(ROOT, 'tools/.cache/band_voice')
LANG = os.path.join(ASSETS, 'lang/en_us.json')
SR = sv.SR
TAKES = 6
RATE = 25
GAIN_DB = -2.5                    # under the boss (his lines are mastered to the same level)

ME = ('You are a member of a Mexican mariachi band, in your charro suit on the stage of a huge coliseum: a real person '
      'reacting in the moment, never a narrator. ')
# line -> (what it sounds like, the delivery)
DIRECTION = {
    'sleepy': ('groggy', 'Mumble it half asleep, eyes still shut, slurred and slow, a lazy drawn-out sigh at the end.'),
    'yawn': ('groggy', 'A big real yawn first, then mumble the question sleepily, slowly.'),
    'kicked': ('yelp', 'Yelp as your chair is kicked out from under you, then hurry, grumbling, flustered.'),
    'ouch': ('yelp', 'You were just whacked on the head: a loud cry of pain, then outraged, indignant.'),
    'ya_voy': ('grumble', 'Grumble it under your breath, annoyed, rubbing your sore head, rolling your eyes.'),
    'sigh': ('grumble', 'A long weary sigh first, then complain tiredly, resigned, under your breath.'),
    'lamp_on': ('cheer', 'Cheerful and proud, calling out as you switch the stage lights on.'),
    'lamp_off': ('cheer', 'Warm and a little sleepy, greeting the sunrise as you switch the lights off.'),
    'hey': ('yelp', 'Outraged shout: someone just ripped your guitar out of your hands.'),
    'ay_dios': ('scared', 'Frightened, breathless, cowering.'),
    'got_it': ('scared', 'Frantic, juggling a guitar thrown at you, then relieved as you catch it.'),
    'p3_what': ('scared', 'Panicked, a loud frightened whisper to the man next to you.'),
    'p3_play': ('scared', 'Urgent, scared hissing whisper to your bandmates.'),
    'p3_loco': ('scared', 'A terrified mutter, eyes wide.'),
    'p3_wings': ('scared', 'Shrieking disbelief: the man in front of you just sprouted wings.'),
    'p3_mama': ('scream', 'A high terrified scream for your mother.'),
    'p3_sorry': ('scared', 'Pleading desperately, cringing.'),
    'p3_dios': ('scared', 'Awestruck terror, almost a whisper.'),
    'p3_stop': ('scared', 'Urgent hiss to stop the music, then a frightened whisper.'),
    'p4_bones': ('cheer', 'Surprised to see your own skeleton, then absolutely delighted, laughing.'),
    'p4_ay': ('cheer', 'A joyful mariachi grito, loud and long, full of party.'),
    'p4_listo': ('moved', 'Moved, quiet and proud, a lump in your throat: your boss asked for one last song.'),
    'p4_hype_last': ('cheer', 'Rallying your bandmates before the last song of your lives: loud, fired up, a shout.'),
    'p4_hype_andale': ('cheer', 'Pumped up and excited, egging the band on, fast.'),
    'p4_hype_eso': ('cheer', 'Fired up, a big shout, fist in the air.'),
    # (2026-10-06) "one last song": the last song of their lives, said to each other before the singer answers him
    'p4_honor_a': ('moved', 'Turning to your oldest friend in the band, the singer: quietly moved, your voice catching, '
                            'a warm smile: you both know this is the last song you will ever play.'),
    'p4_honor_b': ('moved', 'Answering your old friend, a hand on his shoulder: warm, proud, smiling through tears, steady.'),
    'p4_honor_c': ('moved', 'To the whole band, a slow grin spreading, resolve rising into a rallying call at the end.'),
    # (2026-10-06, the user: "the band isn't talking in the phase 4 intro, they are supposed to be hyping each other out") the band
    # egging each other on after he has risen, through the serpents, before his last song
    'p4_hype_look': ('cheer', 'Nudging your bandmate and pointing at your boss, wide-eyed and thrilled, fast and loud: look at him!'),
    'p4_hype_wow': ('cheer', 'Hands on your head in amazement, laughing, hyped out of your mind: what power, brother!'),
    'p4_hype_serp': ('cheer', 'Shouting with disbelief and joy, pointing up at two giant snakes in the sky: serpents!'),
    'p4_hype_epic': ('cheer', 'Rallying the band, fist in the air, voice cracking with excitement: this is going to be LEGENDARY!'),
    'p4_hype_ready': ('cheer', 'A big grin, calling it out to the band like a team captain before the last game: are you ready, boys?'),
    'p4_hype_ready_a': ('cheer', 'The whole band answering at the top of your lungs, a long fired-up shout: READYYY!'),
    'p4_hype_fiesta': ('cheer', 'Pure party energy, a huge laugh in your voice, shouting: let the fiesta begin!'),
    # (2026-12-24, the user: "better cuts like them hugging each other too and saying goodbye and then the main leader in the front is still stoic")
    'p4_miren': ('moved', 'Staring up at the moon as it opens its mouth: hushed, slow, full of awe, a breath between the words, a grown man in his normal low voice.'),
    'p4_nacimos': ('cheer', 'Gripping your bandmate by the shoulders and shaking him before the greatest night of your lives: loud, hoarse, fired up, fast, a grown man shouting from the chest: look at me! We were born for this!'),
    'p4_huesos': ('cheer', 'Shouting back in your bandmate\'s face, laughing, fierce: to the bones, brother! A grown man, from the chest.'),
    'p4_ven': ('cheer', 'A very big man with a deep warm voice, arms wide open, pulling his oldest friends into a bear hug: come here! Loving, laughing, a lump in his throat.'),
    'p4_quiero': ('moved', 'Hugging your brother goodbye, your face in his shoulder: low, thick with tears, meaning every word, a grown man trying not to cry.'),
    'p4_orgullo': ('moved', 'The leader of the band, a stern old maestro who never shows a thing: low, calm, slow, solid, not one word wasted, no tears, no shouting. "Muchachos." A pause. Then the order, quietly, with iron in it.'),
    'p4_maestro': ('cheer', 'Soldiers answering their captain: short, firm, proud, from the chest, all at once.'),
    'gasp': ('yelp', 'A sharp startled gasp, jolted awake.'),
    # (2026-12-24, the user: "when we pan to the mariachi scared they make no sounds") under their breath, as their souls are asked for; and as they go
    'fear_a': ('yelp', 'Terrified, under your breath, shaking your head: a grown man whispering no, no, no, quick and trembling, hardly any voice in it.'),
    'fear_b': ('yelp', 'Terrified, whimpering under your breath with your teeth chattering: a grown man trembling all over, quick shaky little breaths.'),
    'fear_c': ('yelp', 'A very big man with a deep voice, frightened like a little boy, muttering it to himself: low, shaky, a gulp before it.'),
    'fear_d': ('yelp', 'Terrified, praying under your breath, fast and trembling, over and over.'),
    'fear_e': ('yelp', 'The last one left, scared to death, begging in a tiny trembling whisper, close to tears.'),
    'torn_a': ('yelp', 'The breath is ripped out of your chest: one short choked cry, cut off, then nothing.'),
    'torn_b': ('yelp', 'A huge shocked gasp as something is pulled out of your chest, the air rushing out of you.'),
    'torn_c': ('yelp', 'One short frightened cry, choked off at once.'),
    # (2026-12-24) his farewell: one of them starts his name, alone, and then every seat in the house has it (tools/gen_end_sounds.py)
    'p5_name': ('moved', 'Alone in a silent stadium, somebody small in the stands calls the name of a man who is dying: softly, trembling, on the edge of tears, a slow chant, '
                         'the second syllable longer and higher each time, a silence between.'),
    'p5_chant': ('cheer', 'In the stands of a stadium, chanting a man\'s name with everybody else, from the chest: slow, steady, proud, each syllable a drum beat.'),
    # (2026-12-25) his death, made again: the maestro gets to him
    'p5_jefe': ('moved', 'A big man with a deep, hoarse chest voice, on his knees beside a man he loves who is dying: out of breath from running, panting, low and rough, the voice cracking with fear. He calls him twice, a gasp for air '
                         'between, the second time closer and more frightened. Low pitched all the way, never a high shout, never shrill.'),
    'p5_no': ('moved', 'On your knees, holding a dying man, crying and trying not to: barely a voice at all, thick with tears, trembling, very quiet and close, begging him. A grown man, low.'),
    'p5_what': ('moved', 'On your knees, holding a dying man who has just started in terror at something you cannot see: low, close, frightened for him, tears in the voice, a gentle question. A grown man with a deep chest voice.'),
    'p5_happening': ('moved', 'A grown man with a deep, hoarse chest voice, shouting over a storm and an earthquake at the dying man he is holding: terrified, panicking, low, never shrill.'),
    'p5_song': ('moved', 'Holding back tears, very soft and low, asking the dying friend you love which song he wants to hear: barely more than a breath, a sniff before it, tender. A grown man with a deep chest voice.'),
    # (2026-12-25, the user: "he's stoic but he can't keep it in when papon is about to die") a stern old man coming apart, a phrase at a time (PARTS)
    'p5_cant.0': ('moved', 'A stern old bandleader who never shows a thing, finally breaking down in front of the dying man he loves: sobbing, shaking his head, "no, no, no, no" choked, thick with tears, faster and faster, a grown man with a deep chest voice.'),
    'p5_cant.1': ('moved', 'Sobbing openly, a grown man with a deep hoarse voice, gasping for breath between the words: he cannot do what he has been asked, the voice breaking completely.'),
    'p5_cant.2': ('moved', 'Crying, pleading with a dying man like a son with his father: hoarse, deep, broken, the words pushed out between sobs, sinking to almost nothing at the end.'),
    'p5_men.0': ('moved', 'A stern old bandleader with wet eyes ordering his weeping men to stand up straight: low, firm, hoarse, iron in it, but the voice shaking underneath. Not shouted.'),
    'p5_men.1': ('moved', 'A stern old bandleader, wet eyes, proud: low, slow, solid, every word a stone, pride holding back tears. A statement.'),
    'p5_men.2': ('moved', 'A stern old bandleader losing his fight with his own tears in the middle of a sentence: low, slow, the voice cracking on "cries" and giving out there, unfinished.'),
    'p5_men.3': ('moved', 'A stern old bandleader who has just wept with his eyes shut, and has got hold of himself again: two words, "he sings", very quiet, low, certain, proud and tender, tears still in the voice, falling to a full stop.'),
    'p5_count': ('moved', 'A stern old bandleader counting his weeping men into the last song they will ever play for a dying friend: slow, low, steady, hoarse, each number on its own like a step, tears held back in the voice, very tender. Not shouted.'),
    'p5_look': ('moved', 'A grown man on his knees with a dying friend in his arms, lifting him so that he can see something wonderful: hushed, close, warm, tears in the voice, full of awe.'),
    'p5_cry_a': ('moved', 'A grown man in a mariachi band weeping openly for his dying boss: sobbing, gulping air, words lost in it.'),
    'p5_cry_b': ('moved', 'A very big man with a deep voice crying like a little boy, wailing softly, sniffling, unable to stop.'),
    'p5_cry_c': ('moved', 'A grown man sobbing into his hands, praying, the voice shaking and breaking.'),
    'p5_sniff': ('moved', 'A grown man crying quietly: he sniffs hard twice through a blocked, wet nose and lets out one shaky breath. No words, only sniffing.'),
    # (2026-12-18) the finale, Act III: out of the venue's doors for air, he sees his old boss at the back of the line
    'finale_mic': ('yelp', 'Excited, out of breath, shouting over a loud party to your boss, waving him to the stage: hurry, they are all waiting.'),
    # (2026-12-23, the user: "incorrect voice, you used a female voice but just use the one that all the mariachi members use": the take was at 247 Hz, the band
    # speaks at about 120)
    # (2026-12-26, the user: "they should reunite like he should start crying saying how much he missed him")
    'finale_missed': ('moved', 'A grown man with a deep, hoarse chest voice, breaking down in tears in front of the friend he buried three days ago and thought he would never see again: '
                               'crying as he speaks, sniffing, the voice cracking on "missed you", slow, with a shaky breath between the sentences. Low all the way, never shrill.'),
    'finale_jefe': ('cheer', 'A grown man with a deep, warm chest voice, surprised and glad: you just spotted your old boss at the very back of a long line. Call out to him '
                             'across the street in your normal low speaking voice, never high, never shrill: get in here!'),
}
# what is spoken where the bubble's text has stage directions or is not a line
SPOKEN = {
    'yawn': 'Aaaaah... ¿Ya es la hora?',
    'sigh': 'Aaay... Siempre lo mismo con este señor...',
    'gasp': '¡Ah!',
    'fear_a': 'No, no, no, no...',
    'fear_b': 'Ay, ay, ay, ay...',
    'fear_c': 'Ay, mamá...',
    'fear_d': 'Dios mío, Dios mío...',
    'fear_e': 'No, por favor, no...',
    'torn_a': '¡Aaah!',
    'torn_b': '¡Haaah!',
    'torn_c': '¡Ay!',
    'p5_jefe': 'Jefe... ¡Jefe!',
    'p5_no': 'Jefe... no, no...',
    'p5_song': 'Which one... jefe?',
    'p5_count': 'Uno... dos... tres... cuatro...',
    'p5_cry_a': 'No... no, jefe... ay...',
    'p5_cry_b': 'Ay... ay, Papón... no...',
    'p5_cry_c': 'Ay, Dios mío... no...',
    'p5_sniff': 'Snff... snff... hhh...',
    'p5_name': 'Papón... Papón... Papón...',
    'p5_chant': '¡Pa-pón! ¡Pa-pón! ¡Pa-pón! ¡Pa-pón!',
}
EXTRA = {'p5_cry_a', 'p5_cry_b', 'p5_cry_c', 'p5_sniff', 'gasp', 'p5_name', 'p5_chant', 'fear_a', 'fear_b', 'fear_c', 'fear_d', 'fear_e', 'torn_a', 'torn_b', 'torn_c'}                                  # sound cues, not lines (no bubble)
NO_CHECK = {'p5_sniff', 'p3_mama', 'gasp', 'torn_a', 'torn_b', 'torn_c'}                     # a scream or a gasp: Whisper cannot judge it
ENGLISH = re.compile(r'\b(what|do|we|just|play|before|he|kills|us|is|looking|at|has|wings|feel|great|one|last|song)\b', re.I)


# said a phrase at a time: (what is said, seconds of nothing after it)
PARTS = {
    'p5_cant': [('No, no, no, no...', .45), ("I can't, jefe... I can't...", .7), ("We don't know what to do without you.", 0)],
    'p5_men': [('Hold it together, men.', .9), ('We are mariachi.', 1.7), ('And when a mariachi cries...', 2.9), ('He sings.', 0)],
}
# spoken with a word after them, which is cut off again (gen_boss_voice.cut_pad): the clone stops inside a line's last syllable (the user: "that line cuts off at the end")
ANGLO = {'finale_missed', 'p5_song', 'p5_cant.1', 'p5_cant.2', 'p5_men.0', 'p5_men.1', 'p5_men.2', 'p5_men.3', 'p5_look'}          # said, and heard, in English (his accent is in the clone)
PADDED = {'finale_missed', 'p5_song', 'p5_look', 'p5_count'} | {'%s.%d' % (l, i) for l, ps in PARTS.items() for i in range(len(ps))}


def lines():
    lang = json.load(open(LANG, encoding='utf-8'))
    out = {}
    for k, v in lang.items():
        if k.startswith('speech.papon.band.') and not k.endswith('.gloss'):
            line = k[len('speech.papon.band.'):]
            if line != 'count':
                out[line] = SPOKEN.get(line, v)
    for line in EXTRA:
        out[line] = SPOKEN[line]
    for line, ps in PARTS.items():
        out.pop(line, None)
        out.update({'%s.%d' % (line, i): t for i, (t, _) in enumerate(ps)})
    missing = [l for l in out if l not in DIRECTION and l not in MADE_OF_OTHERS]
    if missing:
        raise SystemExit('no direction for ' + ', '.join(missing))
    return out


def take_path(line, k):
    return os.path.join(CACHE, 'takes', '%s_%d.wav' % (line, k))


def takes(only=None):
    modal, vm = sv.modal_app()
    clip, text = sv.reference_clip()
    refs = {'band': [clip, text]}
    todo = [(l, t) for l, t in lines().items() if not only or l in only]
    reqs = []
    for line, t in todo:
        mixed = bool(ENGLISH.search(t))
        reqs.append(dict(id=line, text=t + (' ... Hmm.' if line in PADDED else ''), ref='band', takes=16 if line.startswith('p5_') or line == 'finale_missed' else TAKES, language='English' if line in ANGLO else 'Spanish', stt='en' if line in ANGLO else None if mixed else 'es',
                         instruct=ME + DIRECTION[line][1], gen={'temperature': 1.0}))
    os.makedirs(os.path.join(CACHE, 'takes'), exist_ok=True)
    meta_file = os.path.join(CACHE, 'takes.json')
    meta = json.load(open(meta_file, encoding='utf-8')) if os.path.exists(meta_file) else {}
    with modal.enable_output(), vm.app.run():
        for result in vm.clone.map([refs] * len(reqs), [[r] for r in reqs], [TAKES] * len(reqs)):
            for line, ts in result.items():
                meta[line] = {'text': dict(todo)[line], 'takes': []}
                for k, t in enumerate(ts):
                    if line in PADDED:
                        import io
                        import gen_boss_voice as gbv
                        y, sr = soundfile.read(io.BytesIO(t['wav']), dtype='float32')
                        said, n = [w for w in t['words'] if words(w[0])], len(words(dict(todo)[line]))
                        cut = gbv.cut_pad(y, sr, said, n)
                        cut = cut if cut is not None else gbv.cut_pad(y, sr, said, n, .03)
                        t['uncut'] = cut is None
                        if cut is not None:
                            t['wav'], t['seconds'], t['heard'] = gbv.wav_bytes(cut, sr), len(cut) / sr, ' '.join(w[0] for w in said[:n])
                    with open(take_path(line, k), 'wb') as f:
                        f.write(t['wav'])
                    meta[line]['takes'].append({'heard': t['heard'], 'seconds': t['seconds'], 'sim': t.get('sim'), **({'uncut': t['uncut']} if 'uncut' in t else {})})
                json.dump(meta, open(meta_file, 'w', encoding='utf-8'), ensure_ascii=False, indent=1)


def words(s):
    import unicodedata
    s = unicodedata.normalize('NFKD', s.lower())
    s = ''.join(c for c in s if not unicodedata.combining(c))
    return re.sub(r'[^a-z ]+', ' ', s).split()


def wer(ref, hyp):
    r, h = words(ref), words(hyp)
    d = list(range(len(h) + 1))
    for i in range(1, len(r) + 1):
        prev, d[0] = d[0], i
        for j in range(1, len(h) + 1):
            cur = min(d[j] + 1, d[j - 1] + 1, prev + (r[i - 1] != h[j - 1]))
            prev, d[j] = d[j], cur
    return d[len(h)] / max(1, len(r))


# takes chosen over the automatic pick (it likes a wide range: a shout in a woman's register won it): the ones at the band's own pitch
PICKED = {'p5_song': 3, 'p5_cant.0': 7, 'p5_cant.1': 10, 'p5_cant.2': 12, 'p5_men.0': 5, 'p5_men.1': 6, 'p5_men.2': 15, 'p5_men.3': 3, 'p5_count': 5, 'p5_look': 8,
          'finale_jefe': 1, 'finale_mic': 3, 'fear_a': 0, 'fear_b': 2, 'fear_c': 0, 'fear_d': 2, 'fear_e': 0, 'torn_a': 1, 'torn_b': 0, 'torn_c': 1,
          'p4_miren': 2, 'p4_nacimos': 4, 'p4_huesos': 3, 'p4_ven': 1, 'p4_quiero': 5, 'p4_orgullo': 3, 'p4_maestro': 1}
FEAR = {'fear_a', 'fear_b', 'fear_c', 'fear_d', 'fear_e', 'torn_a', 'torn_b', 'torn_c'}
# seconds of it that are heard: it is torn out of him in the middle of a word (boss/GuardianScene.CRIES)
STOPS = {'fear_a': 1.05, 'fear_d': 1.2, 'fear_e': 1.15}


# semitones down (a shout of his sits at 260 Hz: a bigger man's, 2026-12-25)
LOWER = {'p5_jefe': -3.5}
PICKED.update({'p5_jefe': 1, 'p5_no': 5, 'p5_what': 4})
MADE_OF_OTHERS = {'p5_jefe_a', 'p5_jefe_b'}               # far()


def pick(line, info):
    """Said right (Whisper), not cut off, sounding like the reference, then the liveliest."""
    import gen_boss_voice as gbv
    if line in PICKED:
        return PICKED[line], (False, 0, 0, PICKED[line])
    cands = []
    for k, t in enumerate(info['takes']):
        y, sr = gbv.load_mono(take_path(line, k))
        e = gbv.expressiveness(y, sr)
        err = 0 if line in NO_CHECK else wer(info['text'], t['heard'])
        n = max(1, len(words(info['text'])))
        score = 1.2 * min(e['range'], 16) + 0.5 * min(e['dyn'], 24) + 40 * ((t.get('sim') or 0.9) - 0.9) \
            - 10 * max(0.0, t['seconds'] / n - 0.6)
        if line in NO_CHECK:
            score -= 4 * abs(t['seconds'] - (0.6 if line == 'gasp' else 1.4))
        cands.append((bool(t.get('uncut', gbv.clipped(y, sr))), round(min(err, 0.6) * 4) / 4, -score, k))
    best = min(cands)
    return best[3], best


# from there on, seen to by hand: "He sings." (Rhubarb had it nearly shut all through, and it is said to the camera)
BY_HAND = {'p5_men': (9.2, [[9.37, 'B'], [9.42, 'D'], [9.54, 'B'], [9.62, 'C'], [9.80, 'B'], [9.93, 'G'], [10.01, 'X']])}


def shapes(line):
    """The mouth of a built line, Rhubarb's shapes as Papon's own (2026-12-24, the user: "have their lips move just like how papon is"): by its sounds, whatever language they are."""
    import subprocess
    import tempfile
    import gen_boss_voice as gbv
    y, sr = soundfile.read(os.path.join(ASSETS, 'sounds/voice/band', line + '.ogg'))
    with tempfile.TemporaryDirectory() as d:
        wav, out = os.path.join(d, 'a.wav'), os.path.join(d, 'a.json')
        soundfile.write(wav, y if y.ndim == 1 else y.mean(1), sr, subtype='PCM_16')
        subprocess.run([gbv.rhubarb_exe(), '-q', '-f', 'json', '-o', out, '-r', 'phonetic', '--extendedShapes', 'GHX', wav], capture_output=True, text=True, check=True)
        return [[round(c['start'], 2), c['value']] for c in json.load(open(out, encoding='utf-8'))['mouthCues']]


def lips(only=None):
    """voice/band.json's `mouth` for every line there is (or only those)."""
    from concurrent.futures import ThreadPoolExecutor
    p = os.path.join(ASSETS, 'voice/band.json')
    d = json.load(open(p, encoding='utf-8'))
    todo = [l for l in d['lines'] if not only or l in only]
    with ThreadPoolExecutor(4) as ex:
        d.setdefault('mouth', {}).update(zip(todo, ex.map(shapes, todo)))
    for k, (t, own) in BY_HAND.items():
        if k in todo:
            d['mouth'][k] = [c for c in d['mouth'][k] if c[0] < t] + own
    d['mouth'] = {k: v for k, v in sorted(d['mouth'].items()) if k in d['lines']}
    with open(p, 'w', encoding='utf-8', newline='\n') as f:
        json.dump(d, f, separators=(',', ':'))
    print('lips:', len(todo))


def joined(line, meta, out_dir, mouths, sounds):
    """A line of PARTS: each phrase's take at one loudness, with its silence."""
    import librosa
    import pyloudnorm
    import gen_boss_voice as gbv
    out, starts = [], []
    for i, (_, gap) in enumerate(PARTS[line]):
        starts.append(round(sum(map(len, out)) / SR, 3))
        part = '%s.%d' % (line, i)
        k, why = pick(part, meta[part])
        y, sr = gbv.load_mono(take_path(part, k))
        y = gbv.trim(librosa.resample(y, orig_sr=sr, target_sr=SR), SR, -38, .04, .12 if gap else .3)
        y *= 10 ** ((-20 + QUIET.get(part, 0) - pyloudnorm.Meter(SR, block_size=min(.4, .9 * len(y) / SR)).integrated_loudness(y)) / 20)
        out += [y, np.zeros(int(gap * SR), np.float32)]
        print('%-15s take %d %s %.2fs | %s' % (part, k, why[:3], len(y) / SR, meta[part]['takes'][k]['heard']))
    PARTS_AT[line] = starts
    y = gbv.loudness(np.concatenate(out).astype(np.float32), SR) * 10 ** (GAIN_DB / 20)
    soundfile.write(os.path.join(out_dir, line + '.ogg'), y, SR, format='OGG', subtype='VORBIS')
    env = sv.envelope(y, SR // RATE)
    mouths[line] = [round(float(v), 2) for v in np.clip(env / (np.percentile(env, 97) + 1e-9), 0, 1) ** .8]
    sounds['voice.band.' + line] = {'sounds': [{'name': 'papon:voice/band/' + line, 'attenuation_distance': 48}]}


PARTS_AT = {}                                 # seconds into it each phrase starts (voice/band.json: parts)
QUIET = {'p5_cant.2': -1.0}          # dB off the rest of its line


COUNT = 1.3                                   # seconds between his four numbers: two beats of his last song (gen_boss_voice.beats: end.count; the band comes in on the fifth)


def counted(y):
    """Uno, dos, tres, cuatro, put on the song's own beat: cut apart at the quiet between them, and each begun on its count (the first .65 s in; the file's first tenth is never cut)."""
    m = int(.01 * SR)
    r = np.array([np.sqrt((y[a:a + m] ** 2).mean()) for a in range(0, len(y) - m, m)])
    loud = np.convolve(r, np.ones(5) / 5, 'same') > .06 * r.max()
    runs, a = [], None
    for i, on in enumerate(list(loud) + [False]):
        if on and a is None:
            a = i
        if not on and a is not None:
            runs.append([a, i])
            a = None
    runs = [q for q in runs if q[1] - q[0] >= 6]
    while len(runs) > 4:                                                   # (what belongs together is what is nearest together)
        i = min(range(len(runs) - 1), key=lambda i: runs[i + 1][0] - runs[i][1])
        runs[i:i + 2] = [[runs[i][0], runs[i + 1][1]]]
    assert len(runs) == 4, 'p5_count: %d words' % len(runs)
    print('p5_count words at', [(round(a * .01, 2), round(b * .01, 2)) for a, b in runs])
    out = np.zeros(int((.65 + 4 * COUNT) * SR))
    for i, (a, b) in enumerate(runs):
        w = y[max(0, a * m - 2 * m):min(len(y), b * m + 8 * m)].copy()
        w = w / (np.sqrt((w ** 2).mean()) + 1e-9) * np.sqrt((y ** 2).mean()) * (1, .95, 1, 1.15)[i]
        w[-4 * m:] *= np.linspace(1, 0, 4 * m)
        at = int((.65 + i * COUNT) * SR)
        w = w[:len(out) - at]
        out[at:at + len(w)] += w
    out[0] = 1e-3
    return out


def build(only=None):
    import gen_boss_voice as gbv
    import geo_util
    meta = json.load(open(os.path.join(CACHE, 'takes.json'), encoding='utf-8'))
    out_dir = os.path.join(ASSETS, 'sounds/voice/band')
    os.makedirs(out_dir, exist_ok=True)
    mouths, was = {}, {}
    band_json = os.path.join(ASSETS, 'voice/band.json')
    if os.path.exists(band_json):              # a line with no takes here keeps the mouth it has (all but two were lost to this once)
        was = json.load(open(band_json, encoding='utf-8'))
        mouths = {k: v for k, v in was['lines'].items() if k in lines() or k in PARTS}
    sounds = geo_util.read_sounds()
    said = lines()
    for line in sorted({l.split('.')[0] for l in said}):
        if only and line not in only:
            continue
        if line in PARTS:
            joined(line, meta, out_dir, mouths, sounds)
            continue
        if line not in meta:
            print('no takes:', line)
            continue
        k, why = pick(line, meta[line])
        y, sr = gbv.load_mono(take_path(line, k))
        if sr != SR:
            import librosa
            y = librosa.resample(y, orig_sr=sr, target_sr=SR)
        if line in LOWER:
            import librosa
            y = librosa.effects.pitch_shift(y, sr=SR, n_steps=LOWER[line])
        if line == 'p5_count':
            y = counted(y)
        y = y if line == 'p5_count' else gbv.trim(y, SR) if line not in FEAR else gbv.trim(y, SR, -34, 0.02, 0.1)
        if line in STOPS and len(y) > STOPS[line] * SR:
            y = y[:int(STOPS[line] * SR)].copy()
            y[-int(0.05 * SR):] *= np.linspace(1, 0, int(0.05 * SR))
        y = gbv.loudness(y, SR) * 10 ** (GAIN_DB / 20)
        soundfile.write(os.path.join(out_dir, line + '.ogg'), y, SR, format='OGG', subtype='VORBIS')
        env = sv.envelope(y, SR // RATE)
        env = np.clip(env / (np.percentile(env, 97) + 1e-9), 0, 1) ** 0.8
        mouths[line] = [round(float(v), 2) for v in env]
        # played at volume 1 under the music (client/SoundMix), heard 48 blocks off
        sounds['voice.band.' + line] = {'sounds': [{'name': 'papon:voice/band/' + line, 'attenuation_distance': 48}]}
        print('%-15s take %d %s %.2fs | %s' % (line, k, why[:3], len(y) / SR, meta[line]['takes'][k]['heard']))
    with open(os.path.join(ASSETS, 'voice/band.json'), 'w', encoding='utf-8', newline='\n') as f:
        json.dump({'rate': RATE, 'lines': mouths, 'parts': {**was.get('parts', {}), **PARTS_AT}, 'mouth': was.get('mouth', {})}, f, separators=(',', ':'))
    geo_util.write_sounds(sounds)
    lips(only)


def far():
    """p5_jefe as it gets to somebody who is going (boss/DeathScene pov): slowed, dropped, and from the far end of a tunnel; twice, the second further down it. `--far`"""
    import geo_util
    import librosa
    from sfx import lp, reverb
    p = os.path.join(ASSETS, 'voice/band.json')
    d, sounds = json.load(open(p, encoding='utf-8')), geo_util.read_sounds()
    y, sr = soundfile.read(os.path.join(ASSETS, 'sounds/voice/band/p5_jefe.ogg'))
    y = librosa.resample(y if y.ndim == 1 else y.mean(1), orig_sr=sr, target_sr=44100)
    names = ('p5_jefe_a', 'p5_jefe_b')
    for line, slow, down, cut in ((names[0], .62, 2.0, 1500), (names[1], .55, 3.5, 1050)):
        x = librosa.effects.pitch_shift(librosa.effects.time_stretch(y, rate=slow), sr=44100, n_steps=-down)
        env = sv.envelope(librosa.resample(x, orig_sr=44100, target_sr=SR), SR // RATE)
        env = np.clip(env / (np.percentile(env, 97) + 1e-9), 0, 1) ** .8
        w = np.concatenate([x, np.zeros(int(1.4 * 44100))])
        w = reverb(lp(lp(w, cut), cut), sec=2.6, wet=.5, pre=.05, dark=1600, seed=17)
        w = w + .35 * np.roll(w, int(.09 * 44100))
        w *= 10 ** (-17 / 20) / (np.sqrt(np.mean(w[:len(x)] ** 2)) + 1e-9)
        w = np.tanh(w * 1.15) / 1.15
        w[-4000:] *= np.linspace(1, 0, 4000)
        soundfile.write(os.path.join(ASSETS, 'sounds/voice/band', line + '.ogg'), w, 44100, format='OGG', subtype='VORBIS')
        d['lines'][line] = [round(float(v), 2) for v in env]
        sounds['voice.band.' + line] = {'sounds': [{'name': 'papon:voice/band/' + line, 'attenuation_distance': 48}]}
        # (its mouth is the clear one's, as much slower)
        d['mouth'][line] = [[round(t / slow, 2), c] for t, c in d['mouth']['p5_jefe']]
        print(line, '%.2fs' % (len(x) / 44100))
    with open(p, 'w', encoding='utf-8', newline='\n') as f:
        json.dump(d, f, separators=(',', ':'))
    geo_util.write_sounds(sounds)


if __name__ == '__main__':
    if '--far' in sys.argv:
        far()
    elif '--takes' in sys.argv:
        i = sys.argv.index('--takes')
        takes(set(sys.argv[i + 1].split(',')) if len(sys.argv) > i + 1 else None)
    elif '--build' in sys.argv:
        build(set(sys.argv[sys.argv.index('--build') + 1].split(',')))
    else:
        build()
