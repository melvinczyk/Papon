#!/usr/bin/env python3
"""Chef Papon's phase-two voice: every line he says from the moment he kneels (the cutscene, El Coliseo
Papa and the rest of the fight) in English, in a cloned voice, with the data his mouth needs to say it.

  1. takes   (Modal GPU, profile melvinczyk) Qwen3-TTS-12Hz-1.7B-Base clones the reference recording
             (tools/src/voice/reference.mp3, gitignored: Spanish-accented English, the charm the user wants:
             Antonio Banderas). Each line is directed: its text marks the stresses (capitals) and the
             dramatic pauses (ellipses), and its mood picks the clip to clone from (REFS: shouts from his
             most worked-up sentence, the rest from his liveliest stretch) and an instruction for the
             delivery (DIRECTION). `TAKES` takes a line, different seeds; Whisper transcribes each back,
             and Qwen's speaker embedding scores it against the reference. Cached in
             tools/.cache/voice/takes: only new or changed lines go back to the GPU (tools/voice_modal.py).
  2. pick    never a take the model cut off mid-word; then one that says the line (Whisper, to a quarter
             of the words); then the most expressive: widest pitch range, loudness swing, the pauses.
  3. build   trimmed (a quarter second kept after the last sound, so no word's end is clipped),
             loudness-matched, mono Vorbis at sounds/voice/boss2/<line>.ogg, a sound event
             "voice.boss2.<line>", the bubble text "speech.papon.boss2.<line>", and for the lip sync
             assets/papon/voice/boss2.json:
               lines.<line>.len      seconds
               lines.<line>.mouth    Rhubarb Lip Sync cues [[t, 'A'..'H'|'X'], ...] (PocketSphinx with
                                     the line's text as the dialog, so the phonemes are the right ones)
               lines.<line>.env      loudness 0..1 at `rate` Hz (how wide the mouth opens)
               lines.<line>.pitch    semitones over his median (brows), 0 when unvoiced
               lines.<line>.accent   0..1 spikes on the stressed syllables (nods, brow pops)
               lines.<line>.mood     the expression he wears saying it (client/BossFace)
               beats                 the phase-two cutscene timed to the lines (beats()): PaponBossEntity,
                                     client/Cinematic and gen_boss_anims all read them, so nothing is
                                     talked over and the gestures land on the words. Run
                                     gen_boss_anims.py after this.

  python3.11 tools/gen_boss_voice.py            # generate what is missing, then build
  python3.11 tools/gen_boss_voice.py --redo apology,resume   # new takes for these lines
  python3.11 tools/gen_boss_voice.py --build    # rebuild from the cached takes only (no GPU)
Needs: pip install modal librosa soundfile numpy; ffmpeg; Rhubarb in tools/.cache/rhubarb (macOS build
of 1.13.0); a Modal token for the melvinczyk profile (`python3.11 -m modal token new --profile melvinczyk`).
"""
import argparse
from geo_util import read_sounds, write_sounds
import glob
import json
import os
import re
import subprocess
import sys
import tempfile

import numpy as np
import soundfile

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
ASSETS = os.path.join(ROOT, 'src/main/resources/assets/papon')
CACHE = os.path.join(ROOT, 'tools/.cache/voice')
REFERENCE = os.path.join(ROOT, 'tools/src/voice/reference.mp3')
RHUBARB = sorted(glob.glob(os.path.join(ROOT, 'tools/.cache/rhubarb/Rhubarb-Lip-Sync-*/rhubarb*')))
TAKES = 12
RATE = 50                      # Hz of the env / pitch / accent tracks
# the Modal profile to run on: PAPON_MODAL_PROFILE, else whichever profile is active (~/.modal.toml)
MODAL_PROFILE = os.environ.get('PAPON_MODAL_PROFILE')
# Without the reference recording (it is gitignored: a fresh checkout has none), the clone is taken from his own
# lines already built: the same voice, so new lines match the old ones. name -> lines, joined with a breath
REFS_FROM_LINES = {
    # (2026-10-04: the lines in FRESH are written to sound like a man talking, not reading; the rest as they were built)
    'animated': ['apology', 'charm3'],
    'excited': ['intro', 'despierten'],
}

# The references: the same man worked up, or animated. The clone copies the delivery of the clip it is
# given, so shouts are cloned from his "He will never pay!" and everything else from the liveliest stretch
# of the recording; both with their words as Whisper heard them.
REFS = {
    'animated': ((36.3, 44.5), "Ser mono. Curious, because mono, to be a monkey. But to be a monkey in Spanish, ser mono is "
                               "just to be cute."),
    'excited': ((8.7, 12.1), "You're taking a coffee with somebody who is an encogido. He will never pay!"),
}

# A direction for each mood (the Base model takes an instruction prompt too: tested against none, it
# doubles his pitch range and keeps the voice as close to the reference). Reworked 2026-10-04 (the user: "awkward, not
# natural; more emotion, more charisma, more vocal difference like how a real person talks"): every direction asks for a
# real person talking, not a narrator reading: the pitch rising and falling freely, the pace speeding up and slowing down,
# words leaned into, a breath, a laugh in the voice where it belongs.
NATURAL = ('Talk like a real person in the moment, never like a narrator reading a line: let your pitch rise and fall '
           'freely, speed up and slow down, lean into the important words and throw the small ones away, and breathe. ')
STAR = 'a charismatic, larger-than-life Spanish movie-star villain with a warm Mexican accent'
DIRECTION = {
    'shout': ('excited', NATURAL + 'You are %s, and you are ROARING: explosive, raw, the voice cracking with fury and '
                         'adrenaline, the stressed words hit like punches.' % STAR),
    'angry': ('excited', NATURAL + 'You are %s, and you are furious and offended: big, hot emotion, the voice climbing as '
                         'the anger builds, biting the stressed words.' % STAR),
    'outrage': ('excited', NATURAL + 'You are %s, and a nobody has just insulted you in public: FURIOUS, spitting the words through your teeth, starting '
                           'low and shaking with rage, climbing fast, and exploding on the last two words, which are bellowed. Real anger, never a '
                           'question, never playful.' % STAR),
    'threat': ('excited', NATURAL + 'You are %s, drunk and ENRAGED, roaring a death threat across a street: every stressed word hit like a fist on a table, a short breath of fury before "and LIVES", then the loudest and '
               'longest word of all is the very last one, "TALE", bellowed, held, and slammed shut. It is the END of the sentence: final, falling, nothing left to say after it.' % STAR),
    'triumph': ('excited', NATURAL + 'You are %s, playing your last card like a king: a huge, booming, chest-out announcement, one breath, the last '
                           'word hit hardest of all, bellowed across a stadium, absurdly proud. Loud from the first word to the last, never trailing off.' % STAR),
    'warm': ('animated', NATURAL + 'You are %s: warm, smooth and flirtatious, smiling as you talk, a little chuckle in the '
                         'voice, savouring the words.' % STAR),
    'sweet': ('animated', NATURAL + 'You are %s, talking to a small child you are secretly furious with: soft, slow, far too sweet, '
                          'a frozen smile in the voice, coaxing.' % STAR),
    'caught': ('animated', NATURAL + 'You are %s, your big moment just spoiled by one small, correct question: a pause, then quiet, flat, '
                           'reluctant, mumbling the admission.' % STAR),
    'timid': ('animated', NATURAL + 'You are a small, shy, sweet creature asking an honest question: soft, hesitant, puzzled, the pitch '
                          'rising into the question at the end.'),
    'smug': ('animated', NATURAL + 'You are %s: cocky, smug and delighted with yourself, grinning as you speak, a playful '
                         'lilt that swoops up and down, showing off for a crowd.' % STAR),
    'sly': ('animated', NATURAL + 'You are %s: sly and teasing, playing with your victim like a cat, a dangerous smile in '
                        'the voice, dropping low then lifting on the punchline.' % STAR),
    'pained': ('animated', NATURAL + 'You are %s, hurt and out of breath: winded, gasping between the words, wincing, '
                           'the voice strained and unsteady, but proud.' % STAR),
    'sad': ('animated', NATURAL + 'You are %s, heartbroken: the voice trembling and breaking, close to tears, slow, '
                        'wounded.' % STAR),
    'surprised': ('animated', NATURAL + 'You are %s, caught off guard: genuinely startled, the pitch jumping up, quick and '
                              'breathless, disbelieving.' % STAR),
    'drunk': ('animated', NATURAL + 'You are %s and very drunk: slurring, swaying, the pitch wobbling all over the place, '
                          'indignant and silly.' % STAR),
    'cold': ('animated', NATURAL + 'You are %s, suddenly deadly serious: quiet, low and controlled, the menace under '
                         'the calm.' % STAR),
    'evil': ('animated', NATURAL + 'You are %s, savouring your power: low, slow and dangerous, a villain who has just '
                         'remembered what he can do.' % STAR),
    'menace': ('animated', NATURAL + 'You are %s, savouring your power: low and dangerous, the voice purring with menace '
                           'and a hint of a smile. Natural word lengths, no stretched vowels.' % STAR),
    'contempt': ('animated', NATURAL + 'You are %s, seething, insulted to the core: contemptuous, the voice tight and '
                             'clipped, then flaring up.' % STAR),
    'sincere': ('animated', NATURAL + 'You are %s, and for once you mean every word: soft, quiet and sincere, grateful and a '
                            'little moved, speaking gently to old friends, no showing off.' % STAR),
    'prophet': ('animated', NATURAL + 'You are %s, an ancient god speaking to his worshippers: solemn and stirring, the voice '
                            'rising with fervour, slow and full of meaning.' % STAR),
    # (2026-10-04, phase four retaken: "more depth and emotion, flowing like sentences; when he screams, his voice must show it")
    'scream': ('excited', NATURAL + 'You are %s, and you are SCREAMING at the top of your lungs: raw, ragged and enormous, '
                          'the throat tearing, the voice cracking and breaking on the loudest words, pure power and pain pouring out '
                          'of you. Never calm, never spoken: a real scream.' % STAR),
    'wounded': ('animated', NATURAL + 'You are %s, badly wounded and deadly serious: out of breath, panting between the words, '
                            'quiet and hoarse, wincing with pain, but steady and proud. No jokes in it.' % STAR),
    'grave': ('animated', NATURAL + 'You are %s, an ancient guardian telling the story of your long life: serious, low and '
                          'heavy with memory, unhurried, every sentence flowing into the next, the weight of ten thousand years in '
                          'your voice.' % STAR),
    'host': ('animated', NATURAL + 'You are %s, back behind the counter of your own taco truck, and there is nowhere you would rather be: warm, unhurried, a little amused, the smile '
             'audible, completely at ease, talking to somebody you like. Not loud.'),
    'verdict8': ('animated', NATURAL + 'You are %s, deadpan: one single word, low, flat and slow, letting it hang there, enjoying how much it scares him.'),
    'dying': ('animated', NATURAL + 'You are %s, dying, and at peace with it: very soft, slow and close, almost a whisper, little breath left between the '
              'words, warm and tender, never crying, a faint smile in the voice.' % STAR),
    'refusing': ('animated', NATURAL + 'You are %s, on the ground and unable to get up, and you will not accept it: straining, gasping between the words, teeth '
                 'clenched, the voice giving out at the end.' % STAR),
    'dry': ('animated', NATURAL + 'You are %s: dry, deadpan and knowing, a tired half smile in the voice, understated.' % STAR),
    # (2026-12-25, his death made again: no scream anywhere in it; what he says is short and plain)
    'itsyou': ('animated', NATURAL + 'You are %s, badly hurt and out of breath, and you have just recognised the person standing over you: it is the one the prophecy promised. Dread, then panic: "No" low and stunned, "no, no, no" quicker '
               'and quicker, backing away from it, a gasp, and then "it\'s YOU" hoarse, shaking, disbelieving, "you" the heaviest word of all. Frightened, never shouted, never screamed.' % STAR),
    'letgo': ('animated', NATURAL + 'You are %s, dying, and you have just understood that your life\'s work is finished: quiet, hoarse, worn out, little breath left. "All this time" almost to yourself, a long breath, then plainly, each sentence '
              'stepping down lower than the last, the voice cracking once on "over". Not a question. It simply goes out of you.' % STAR),
    'comfort': ('animated', NATURAL + 'You are %s, dying, and comforting a stadium full of people who love you: soft, warm and plain, a tired smile in the voice, like a father to a crying child. Two short sentences, easy, falling, sure of it.' % STAR),
    'warmseat': ('animated', NATURAL + 'You are %s, dying, saying one last thing to a friend: very soft, close and slow, a small smile in the voice, little breath left, trailing off gently at the end as if there is one more word to come.' % STAR),
    'awed': ('animated', NATURAL + 'You are %s, badly hurt, held in a friend\'s arms, staring at somebody and telling your friend who it is: hushed, slow, awed and frightened, hardly any breath, every word clear.' % STAR),
    'foryou': ('animated', NATURAL + 'You are %s, dying, and you have just understood what your whole life was for: slow, quiet, hoarse, deeply moved, a sad smile coming into the voice, pausing, and the last word soft and certain, to the person in front of you.' % STAR),
    'myend': ('animated', NATURAL + 'You are %s, dying, and you accept it: very quiet, slow, plain and heavy, one long breath, falling to the end, no drama.' % STAR),
    'warning': ('animated', NATURAL + 'You are %s, dying, and you suddenly realise something terrible is about to happen to the whole world: quiet and grave, the worry growing with every word, the last word left hanging as if you were cut off.' % STAR),
    # (2026-12-27, the user: "the no sounds stupid and needs to be redone") not a cry any more: it goes out of him
    'itbegan': ('animated', NATURAL + 'You are %s, badly hurt, looking up as the sky breaks open over your people. The thing you have feared for centuries has just happened. First "No": short, low, under your breath, all the air going out of you, stunned, like a man who sees it and does not want to. A real silence. Then "it has already started": quiet, hoarse, grave, slowly understanding it, the voice heavy with dread and going DOWN to the last word. Never shouted, never stretched, never a question, never theatrical.' % STAR),
    # (and again the same day: "worse, no emotion and very flat") three ways to feel it (tools/line_ways.py)
    # (2026-12-27, the user: "that entire line needs to be re done because it sounds bad and has a hmmm in it") the coupon, said through, three ways (tools/line_ways.py)
    'confide': ('animated', NATURAL + 'You are %s, sitting down beside somebody after a hard fight, turning an old ticket over in your fingers, telling them the truth at last. Warm, intimate, a real smile in the voice: "I knew it was real" lightly, "the moment I saw it" tender and amused. You look up from the ticket. "I had to see..." slower, drawn out, wondering. A pause, eye to eye. Then "if YOU were": "you" long, deep and full of meaning, "were" falling softly after it. Never flat, never a question.' % STAR),
    'moved': ('animated', NATURAL + 'You are %s, and you have waited centuries for this person. You hold their ticket, and it moves you: the voice rich, low, thick with feeling, taking its time. "I knew it was real, the moment I saw it", a wondering confession, the pitch lifting on "real". "I had to see...", a breath caught in it. Then "if YOU were", with deep respect, "you" the heart of the whole line, swelling and landing. Heartfelt, musical, alive, never read out.' % STAR),
    'testing': ('animated', NATURAL + 'You are %s, sly and proud of your own trick, holding up a ticket you once called a fake: "I KNEW it was real, the moment I SAW it", playful, a chuckle behind it, the voice dancing. Then the smile goes. "I had to see...", leaning in, suddenly serious and quiet. Then "if YOU were", slow, weighty, admiring, "you" the biggest word, going down on "were". Charismatic, full of changes, never monotone.' % STAR),
    'horror': ('excited', NATURAL + 'You are %s, on your knees and bleeding, and the sky has just been torn open over everybody you love. "No!" bursts out of you: a gasp of pure horror, the voice jumping up and cracking. You cannot breathe for a moment. Then "it has already STARTED!", loud, shaking, terrified, over the roar of it, climbing to "started" and breaking on it. Huge raw fear, wide eyes, nothing held back.' % STAR),
    'heartbreak': ('excited', NATURAL + 'You are %s, dying, watching the end of the world you guarded for centuries, and it is too late. "No..." is torn out of you, aching, the voice trembling and close to tears, swelling and then giving way. Then "it has already started": choked, sobbing under the words, "already" wrung out of you, the voice cracking on "started" as you realise you failed them. Enormous grief, never flat, never calm.' % STAR),
    'desperate': ('excited', NATURAL + 'You are %s, wounded, trying to get up, shouting at the sky in anguish. "No!" from the bottom of the chest, furious and pleading at once, hoarse. A ragged breath. Then "it has ALREADY started!", panicked, urgent, the pitch leaping up on "already" and crashing down on "started", turning to the only person who can stop it. Passionate, frantic, full of voice.' % STAR),
    'lowno': ('animated', NATURAL + 'You are %s, badly hurt, seeing the sky break open over your people: one short, low, hoarse "no", breathed out in disbelief and dread, falling. Not a shout, not stretched, not a question.' % STAR),
    'encore': ('animated', NATURAL + 'You are %s on stage, having just knocked somebody flat in front of a full house. "Encore?": amused, eyebrow up, a hand to your ear, really asking. Then warm and silky, leaning in as if doing them a favour, "for you, amigo", a wicked little pause, and "anything" slow, rich and dangerous, savoured, going down at the end. A showman enjoying himself.' % STAR),
    'wherego': ('excited', NATURAL + 'You are %s on stage, and somebody in the ring is running away from you in the middle of your show. Calling after them across an arena: "Where are you GOING?", loud, insulted and laughing at it at once, the voice swooping up on "going". Then "The show is HERE!", big, proud, arms wide, landing hard on "here". Playful and full of life, never a flat shout.' % STAR),
    'salsa': ('animated', NATURAL + 'You are %s, standing over somebody you have just beaten, hat over your heart. "Rest in peace", mock solemn, slow and low like a priest at a funeral. A pause: you cannot help yourself. Then "and in salsa", with a grin breaking through, relishing it, the word "salsa" rolled and warm with its Spanish vowels, dropping at the end. A deadpan joke, perfectly timed.' % STAR),
    'begun': ('animated', NATURAL + 'You are %s, badly hurt, looking up at the sky as it goes wrong: stunned, low, a whisper of dread, short of breath.' % STAR),
    'hurry': ('excited', NATURAL + 'You are %s, badly hurt, shouting over a storm and an earthquake with the last strength you have: urgent, desperate, hoarse, a command, fast, every word clear.' % STAR),
    'suits': ('animated', NATURAL + 'You are %s, dying in peace at sunrise, looking up at a friend sitting on your throne: a breath of a laugh first, then fond, proud, teasing, very soft and tired, falling at the end.' % STAR),
    'askssong': ('animated', NATURAL + 'You are %s, dying in peace, asking your oldest friend for one last favour: very soft, slow, warm, tired, little breath left, falling at the end.' % STAR),
    # (2026-12-25, the user on the third version: "it's you" "too soon" and "like it's an end of the sentence"; "his pitch goes up at the end of each phrase"; "too sudden he doesn't pause";
    # "doesn't sound frantic and worried and has no emotion"; "needs more emotion"; "sounds like he's literally saying heh") a phrase at a time, each directed on its own
    'nodread': ('animated', NATURAL + 'You are %s, badly hurt, and you have just looked up at the person standing over you and seen something impossible: one word, low, breathed out, stunned, falling.' % STAR),
    'nopanic': ('animated', NATURAL + 'You are %s, badly hurt, backing away from something you cannot accept: "No, no, no" quick and shaking, each one more frightened than the last, hardly any breath, the last one trailing away into silence.' % STAR),
    'recognise': ('animated', NATURAL + 'You are %s, face to face at last with the one a prophecy promised thousands of years ago: grave, slow and deadly serious, low in the chest, close. "It\'s" held for a moment, then "YOU" long, heavy and certain, the most important '
                  'word of your life, the pitch sinking on it to a full stop. A revelation, never a question, never thrown away.' % STAR),
    'thewarrior': ('animated', NATURAL + 'You are %s, badly hurt, telling the friend who holds you who is standing there: hushed, grave, full of dread and reverence, slow, every word heavy, the pitch stepping DOWN and landing low. A statement of fact, never a question.' % STAR),
    'cantbe': ('animated', NATURAL + 'You are %s, dying, and a terrible thought has just reached you: it starts slow, almost to yourself, a pause after "world", and then fear floods into the voice, "CAN\'T" cracked and urgent, "guardian" heavy and falling. Real alarm, hoarse.' % STAR),
    'evenfor': ('animated', NATURAL + 'You are %s, dying, afraid, looking up at the sky as it starts to change: a frightened whisper, quick, the last word hanging unfinished as something cuts you off.' % STAR),
    'nohorror': ('excited', NATURAL + 'You are %s, staring up at a sky that is tearing open: one word, a horrified gasp, "No", long, shaking, wide-eyed.' % STAR),
    'already': ('excited', NATURAL + 'You are %s, badly hurt, on your knees, watching the sky come apart over your people: the thing you have been afraid of for centuries, and it is here. Slow, heavy, horrified, the voice shaking and breaking: "It has" on a breath, "already" dragged out of you, a moment where you cannot say it, then "started" low and hoarse and devastated. Never fast, never flat.' % STAR),
    'hurryup': ('excited', NATURAL + 'You are %s, screaming over an earthquake at the only person who can stop it: one word, enormous, raw, desperate, torn out of the chest.' % STAR),
    'balance': ('excited', NATURAL + 'You are %s, screaming over an earthquake while the world falls apart around you: desperate, terrified, hoarse, at the top of your lungs, "BALANCE" long and breaking.' % STAR),
    'begthrone': ('excited', NATURAL + 'You are %s, dying, pointing at a throne with the last of your strength, begging and commanding at once: raw, desperate, the voice breaking with emotion, tears in it, shouted over a collapsing world.' % STAR),
    'chuckle': ('animated', NATURAL + 'You are %s, dying in peace, seeing a friend sit in your chair: a small, tired, breathy chuckle, real and fond, mostly air through the nose, shoulders shaking once or twice, fading out. No words at all.' % STAR),
    'suitsyou': ('animated', NATURAL + 'You are %s, dying in peace at sunrise, looking up at a friend sitting on your throne: very soft, close and tired, deeply proud, a smile in the voice, slow, "suits" the warm word, falling to a full stop.' % STAR),
    # (2026-12-25, the user on the fourth: "should be in a tamer voice, every end of the line has his voice pitched up"; "he just smiles and says, so... it really is true"; "redo the NO";
    # "not emotional enough and just sounds like one sentence being said fast"; amigo "needs to be sincere")
    'spent': ('animated', NATURAL + 'You are %s, lying on your back, beaten, hardly any strength left: tame, low, worn out, almost talking to yourself, a breath before it, slow, the pitch stepping DOWN and landing low. Stubborn, but quiet. Never raised, never a question.' % STAR),
    'itistrue': ('animated', NATURAL + 'You are %s, badly hurt, held in a friend\'s arms, looking up at somebody you have waited centuries for, and you smile: "So" on a long soft breath, a pause while it sinks in, then "it really is true" slow, low, full of quiet wonder, at peace with it, '
                 '"true" the warm heavy word, falling to a full stop.' % STAR),
    'thenono': ('excited', NATURAL + 'You are %s, watching your home being torn apart in front of you, too hurt to stop it: a long, raw, desperate cry of "no", from the bottom of the chest, the voice cracking open in the middle of it and falling away in grief at the end. Heartbroken, pleading with the sky. Not a bark, not a shout of anger.' % STAR),
    'youknow': ('animated', NATURAL + 'You are %s, dying, smiling at your oldest friend, who has asked which song you want: you both know there is only one. Very soft, close, slow, deeply tender, a smile and tears in the voice at once; "You know" on a breath, a long pause as you look at each other, '
                'then "the one" warm and low, falling to nothing.' % STAR),
    'sincere': ('animated', NATURAL + 'You are %s, dying, and this is the last word you will ever say: "amigo", to a stranger who has become a friend. Completely sincere, no joke in it, no show: soft, deep, close to the ear, grateful, moved, the middle of it held long and warm, the end sinking away into breath.' % STAR),
    'lastword': ('animated', NATURAL + 'You are %s, dying, and this is the last word you will ever say, to a friend, with a wink: one single word, very soft, warm, low, unhurried, fond, falling to a full stop.' % STAR),
    'awe': ('animated', NATURAL + 'You are %s, quietly overwhelmed: hushed, full of wonder and hope you hardly dare to feel, '
                        'the voice catching, almost a whisper.' % STAR),
    # (2026-12-24, scene 5 again, the user: "weak ... he pauses between this and scar"; "supposed to be a backhanded rhetorical question"; "there is no pause ... emphasis on YOU")
    'scartale': ('animated', NATURAL + 'You are %s, leaning in close to tell somebody a story he has been dying to tell: quiet, low and dangerous, and enjoying it, half a smile in the voice. The whole question '
                 'comes out in ONE breath with no pause anywhere in it, the words running into each other, slowing and sinking onto "this scar", said together, the lowest, longest and heaviest of all. Not hurt, not panting.' % STAR),
    'backhand': ('animated', NATURAL + 'You are %s, holding up the head of a rival you beat long ago, vain and amused: a backhanded, rhetorical question you already know the answer to. Airy mock curiosity, light and quick on '
                 '"did he say anything", then lingering on "about ME", the pitch swooping up on "me" and curling lazily back down: a smirk you can hear.' % STAR),
    'ofcourse': ('animated', NATURAL + 'You are %s, answering your own question at once, smug and delighted: a short laugh in the voice, "of COURSE he did", dismissive, stepping down and landing flat on "did", as at a full stop.' % STAR),
    'myname':   ('animated', NATURAL + 'You are %s, landing the punchline about a dead rival who never stopped talking about you: vain, pleased with yourself, leaning hard and slow on "MY NAME", then throwing "out of his mouth" away with a '
                 'shrug, falling to the end. A statement, never a question.' % STAR),
    'knewit':   ('animated', NATURAL + 'You are %s, finally admitting something you have kept to yourself: low, close and warm, a private smile in the voice, sure of it, falling to a full stop.' % STAR),
    'hadtosee': ('animated', NATURAL + 'You are %s, close to somebody, choosing the next words with care: low and slow, "I had to... see", the voice hanging in the air on the last word, unfinished, as if weighing them up.' % STAR),
    'ifyou':    ('animated', NATURAL + 'You are %s, a finger on somebody\'s chest, looking them dead in the eye: low, slow and grave. "YOU" is the loudest, longest and heaviest word by far, "were" falls away under it. Not a question.' % STAR),
    # (2026-12-24, scene 5 for the last time: he sits down on the edge of the stage, under it, and says so)
    'upthere':  ('animated', NATURAL + 'You are %s, worn out, sat down at last beside a friend after the longest night of your life, tipping your head at something above you without looking at it: quiet, low, conversational, a tired warmth in the voice. An easy question that expects no answer.' % STAR),
    'neversat': ('animated', NATURAL + 'You are %s, tired, telling a friend a plain fact you have never told anybody: quiet and low, slow, no drama in it at all, a small weight on "never", falling to a full stop.' % STAR),
    'notonce':  ('animated', NATURAL + 'You are %s, very quiet, almost to yourself: three words with a little air between them, low and even, the last one the lowest, falling to a full stop. Not sad, not proud: simply true.' % STAR),
    # (2026-12-24, scene 6 again: a man asking everybody he loves to die for him)
    'callone': ('animated', NATURAL + 'You are %s, looking up at thousands of people you love on the last night of their lives, and your voice nearly breaks on it: low, thick with feeling, trembling, a breath caught in the throat, tears held back. Slow. You can hardly get the word out.' % STAR),
    'lastfight': ('animated', NATURAL + 'You are %s, telling the people you love the worst news there is, and not hiding from it: grave, raw and heavy, the voice shaking with feeling and then hardening, "LAST" hit hard, "our people" said with love and grief. Not a speech: it hurts to say.' % STAR),
    'notalone': ('animated', NATURAL + 'You are %s, the proudest man alive, admitting it for the first time in your life: quiet, hoarse, ashamed and honest, the voice cracking on "alone" and sinking away to almost nothing.' % STAR),
    'everything': ('animated', NATURAL + 'You are %s, about to ask people you love for their lives: it starts low and shaking, a sob swallowed, and it climbs; "everything" is torn out of the chest, desperate and burning.' % STAR),
    'hearts': ('animated', NATURAL + 'You are %s, on your knees before a whole stadium with your arms open, begging and commanding at once: a loud, passionate cry from the bottom of the chest, the voice rough and cracking with emotion, tears in it, "HEARTS" long and wide open.' % STAR),
    'souls': ('animated', NATURAL + 'You are %s, louder than you have ever been, crying out to a whole stadium for the last thing they have: desperate, thunderous, the voice breaking with passion, "SOULS" enormous and held for a long time.' % STAR),
    'strength': ('animated', NATURAL + 'You are %s, at the very top of your voice, arms up to the moon, everything you have left in it: a huge, soaring, heartbroken, glorious war cry, every word hammered, "STRENGTH" the biggest of all, held until the breath is gone.' % STAR),
    # (2026-12-24, the user: "my sisters" "sounds like a woman", and the lines in the dark "like he is speaking in a small room ... and its also pitched down": no whispering at an
    # ear, no "as deep as you can"; his own voice, close, with everything in it; and nothing done to it after)
    'sisters': ('animated', NATURAL + 'You are %s, a big, broad man with a deep, rough, manly chest voice, greeting his people the way an old general says goodbye to his soldiers: low, solid, warm and grave, the second half as deep and as firm as the first, a full stop at the end of each. Not soft, not sweet, not breathy, never high.' % STAR),
    'baked': ('animated', NATURAL + 'You are %s, in your own full speaking voice, close to the microphone, clear, bright and dry: relaxed, amused, completely sure of yourself, half a smile in it, like a man with the winning card in his hand. "Half baked" is the joke and you enjoy it: punched, and falling to a full stop. Not a whisper, no echo.' % STAR),
    'iam': ('animated', NATURAL + 'You are %s, in your own full speaking voice, close to the microphone, clear, bright and dry: calm, proud and certain, taking your time, every word firm, all the weight on your own name, falling to a full stop. Not a whisper, not a growl, no echo.' % STAR),
    # (2026-12-24, after the smirk: these three were an octave up, or flat)
    'muchachas': ('animated', NATURAL + 'You are %s, calling across a packed dance hall with a huge grin, dry and close to the microphone: open, hearty, playful, in your normal chest voice, a grown man, never high, '
                              'never squeaky, no falsetto. "HEY!" is big and short; a beat; then "where are my muchaCHAS?" swings like a man who is already dancing.' % STAR),
    'gotit': ('animated', NATURAL + 'You are %s, spinning a partner and delighted with yourself, dry and close to the microphone: two short laughs from the chest, "Ha ha!", then proud, bouncing: "I STILL got it!" A grown '
                          'man in his normal voice, never high, no falsetto, no giggle.' % STAR),
    'talk': ('animated', NATURAL + 'You are %s, a champion who has waited years for a real fight and has just got one, dry and close to the microphone: a rush of joy, "Now we are" quick and rising, and then "TALKING!" hit hard, '
                         'wide open, from the chest, laughing. Never flat.' % STAR),
    # (2026-12-24, the user: "you left out the "it's not a fight it's a dance" lines") said over her shoulder, dancing
    'dance': ('animated', NATURAL + 'You are %s, dancing with a beautiful woman in front of a whole stadium and talking over her shoulder to the man you are about to fight, dry and close to the microphone: smooth, '
                          'smiling, enjoying every word: "This was never a fight, amigo." warm and amused; "It is a DANCE." with relish; then playful, "Keep up with me..." drawn out, a short pause, and low, hard '
                          'and final: "or fall." Your normal chest voice, never shouting, never a narrator.' % STAR),
    # (2026-12-24, the user: "now we're talking is so monotone and no emotion ... it should be like COME ON... SHOW ME A GOOD TIME": all of these taken again, shouted as his "GRANT ME YOUR
    # STRENGTH" was, a feeling to each and the place where it peaks)
    'summon': ('animated', NATURAL + 'You are %s, arms open under the moon, calling a god down out of the sky by his name so that he hears it up there: at the very top of your voice, a huge, thunderous, soaring cry from the '
                           'bottom of the chest, wild with awe and joy, the stressed syllable the highest and held for a long time, ringing across a stadium.' % STAR),
    'comedown': ('animated', NATURAL + 'You are %s, giving an order to a god and loving it: loud, hungry, commanding, from the chest, "DOWN" dragged out and dropping hard, a growl of pleasure under it.' % STAR),
    'mythrone': ('animated', NATURAL + 'You are %s, showing a god the fool who dares to challenge you: it starts low, sly and mocking, and it climbs, and "MY THRONE" is roared, outraged and delighted at once, the biggest thing in the line.' % STAR),
    'blaze': ('animated', NATURAL + 'You are %s, a champion who has been bored for centuries and at last, at LAST, has a real fight in front of him: exploding with joy, a wild grin, almost laughing, shouting it to a whole stadium: '
                          '"NOW" punched, "we\'re" thrown away, and "TALKING" enormous, wide open, leaping up in pitch and falling hard at the end.' % STAR),
    'comeon': ('animated', NATURAL + 'You are %s, roaring at the man in front of you to hit you with everything he has, arms wide open, out of your mind with joy: two words at the very top of your voice, "COME" short and hard, "ON" '
                           'huge, rising, and held until the breath is gone. A real roar from the chest.' % STAR),
    'goodtime': ('animated', NATURAL + 'You are %s, screaming the last words of your life to a whole stadium in pure ecstasy: "SHOW ME" hammered one word at a time, a breath, and then "A GOOD TIME" louder than anything you have '
                             'ever said, soaring, "TIME" held long and wide open, the voice cracking with joy.' % STAR),
    'heygirls': ('animated', NATURAL + 'You are %s, bursting into a packed dance hall that has been waiting all night for you: one enormous, joyful shout, "HEY!", from the chest, a grown man, never squeaky.' % STAR),
    'wheregirls': ('animated', NATURAL + 'You are %s, a showman with a huge grin working a packed dance hall: swinging, teasing, half singing it, every word dancing, "muCHAchas" the highest and the longest, thrown out to the back row. '
                               'A grown man in his chest voice, never falsetto.' % STAR),
    'senores': ('animated', NATURAL + 'You are %s, taking your hat off to the men who have played for you all your life: one word, slow, warm, low, your throat tight, respect and love in it.' % STAR),
    'anhonor': ('animated', NATURAL + 'You are %s, saying goodbye to your oldest friends and trying not to cry: warm and low, the voice catching on "honor", then smiling through it on "every single night", which slows down and sinks.' % STAR),
    'lastsong': ('animated', NATURAL + 'You are %s, asking your oldest friends for one last favour before you die: it starts soft and it builds, lifting on "one last SONG" with fire and tears in it, proud, and falls, gently, on "for me".' % STAR),
    'neverfight': ('animated', NATURAL + 'You are %s, dancing cheek to cheek and grinning at the man you are about to fight: velvety, teasing, amused, "never" stretched and savoured, "amigo" dropped at the end like a wink.' % STAR),
    'adance': ('animated', NATURAL + 'You are %s, giving away the great secret of your life with a flourish, dancing: "It is" quick and light, a tiny pause, and "a DANCE" sung out, big, proud, joyful, leaping up in pitch and landing.' % STAR),
    'keepup': ('animated', NATURAL + 'You are %s, daring a man to dance with you: playful, sing-song, rising, every word a step, the last one left hanging in the air with a grin.' % STAR),
    'orfall': ('animated', NATURAL + 'You are %s, and the smile is gone all at once: two words, low, hard and slow, from the bottom of the chest, a blade in them, "FALL" the heaviest, dropping to a dead stop. Not a whisper.' % STAR),
    'god_name': ('animated', NATURAL + 'You are %s, on a stage under an open night sky, calling a god down out of the moon by his name, dry and close to the microphone: one word, huge, proud, from the chest, the stressed '
                             'syllable long and rising, joy and awe in it, nothing after it.' % STAR),
    'amigo': ('animated', NATURAL + 'You are %s, and a whole stadium has just gone quiet for you, dry and close to the microphone: calm, clear, a small dangerous smile in it, unhurried: "One last dance..." with the voice '
                          'moving on "last" and "dance"; and then "amigo", lower, warm, put down like the winning card. Your normal speaking voice, not a whisper.' % STAR),
    'final': ('animated', NATURAL + 'You are a larger-than-life movie-star villain with a deep, rich voice, close to the microphone, clear, bright and dry, saying your title like a king, in plain American English with no accent at all: "GAR-dee-un", all the weight on "GAR", the end of it short and light. Majestic, powerful, slow, from the chest, falling to a full stop. Not shouted, not a growl, no echo.'),
    'majestic': ('animated', NATURAL + 'You are %s, revealing your true name as a god: deep, slow, resonant and commanding, '
                             'every word heavy and proud, the voice swelling on the last words.' % STAR),
    'joy': ('animated', NATURAL + 'You are %s, having the time of your life at a fiesta: delighted, laughing as you talk, '
                        'bouncing and playful, the pitch leaping up on the fun words.' % STAR),
    # (2026-10-05) phase four's big cries, from the same reference as his monologue: the 'excited' cut at temperature 1.0
    # gave screams that sounded like another man (the user: "clearly a different tts voice")
    'cry': ('animated', NATURAL + 'You are %s, crying out with your whole chest: passionate, powerful and full of feeling, the '
                        'voice swelling and straining on the big words, but always your own warm voice, every sentence carried '
                        'through to its end like a man in the moment, not a scream.' % STAR),
    'intense': ('animated', NATURAL + 'You are %s, deadly serious and burning with intensity: low and hard, then rising, '
                            'every word meant, a challenge thrown down.' % STAR),
    # (2026-10-05, the user: "I will not make his mistake" was not working: "more serious, more controlled, more matter-of-fact,
    # more confident and deliberate, better articulated... a cold, decisive statement from a character who has made up his mind";
    # no NATURAL here: its pitch swings were the theatrics)
    # (2026-12-14) the finale: a ghost late for his own party. (2026-12-17) Retaken: one man in one scene, the showman's charm in
    # every line, talking to the people in front of him, never announcing
    # (2026-12-17, the user: "his lines have no emotion to them and some cut off and arent paced very well, like when he freaks out
    # about being late, its very monotone and bland") Retaken big: each direction names the feeling, where it peaks and what the
    # voice does there; none of them says quiet or conversational any more (that is what flattened them).
    'showman': ('animated', NATURAL + 'You are %s, a born showman drinking in a standing ovation: radiant, laughing with '
                            'delight, showering thanks on your adoring public, then mock-modest on the last words, begging them to '
                            'stop and hoping they never will. Big swooping pitch, pure charisma.' % STAR),
    'strained': ('animated', NATURAL + 'You are %s, stuck fast in a tiny window and pushing with all your might while pretending '
                             'nothing is wrong: the voice squeezed and straining, teeth gritted, polite and cheerful on top of it, '
                             'then bursting out grandly on the last word.' % STAR),
    'realising': ('animated', NATURAL + 'You are %s, making a small, strange discovery: puzzled, the voice going up in a question, '
                              'then dropping flat and astonished on the last word as it sinks in.' % STAR),
    'vain': ('animated', NATURAL + 'You are %s, admiring yourself in a mirror and falling in love all over again: thrilled, purring, '
                         'the voice climbing with delight and landing on the last word with a kiss.' % STAR),
    'touched': ('animated', NATURAL + 'You are %s, moved almost to tears by a present: a little gasp, the voice melting, '
                            'high and sweet with joy, a hand on your heart, gushing.' % STAR),
    'aside': ('animated', NATURAL + 'You are %s, sharing a delicious secret with the audience: a shrug, then smug and sparkling, '
                          'a chuckle bubbling up under the last words, a wink you can hear.' % STAR),
    'flattered': ('animated', NATURAL + 'You are %s, spotting a present with your name on it: a delighted little gasp on the first '
                              'word, curiosity dancing upward, then coy and thrilled on the last words.' % STAR),
    'outraged': ('excited', NATURAL + 'You are %s, reading the most insulting thing you have ever seen: the first words a shrill, '
                            'incredulous question, a wounded breath, then the last words explode, the voice cracking with '
                            'operatic outrage.' % STAR),
    'calling': ('excited', NATURAL + 'You are %s, shouting across a field after fans who are running away: loud, bright and '
                           'desperate, pleading, then selling it like a market trader, the last words sung out with hope.' % STAR),
    'adoring': ('animated', NATURAL + 'You are %s, finding the one person who did not run away: overjoyed, then suddenly choked up, '
                            'the voice trembling with gratitude on the last words.' % STAR),
    'dawning': ('animated', NATURAL + 'You are %s, as a terrible thought creeps up on you: slow and suspicious on the first word, '
                            'then each word quicker and higher, dread rising.' % STAR),
    'panic': ('excited', NATURAL + 'You are %s in a complete panic: you gasp, you yelp, the voice shoots up an octave, breathless '
                         'and shaking, words tumbling over each other, and the last word is a wail of despair.' % STAR),
    'frantic': ('excited', NATURAL + 'You are %s, frantically searching yourself for something you have lost: muttering at high '
                           'speed, faster and faster, breath short, until the last word bursts out as a desperate cry.' % STAR),
    'sheepish': ('animated', NATURAL + 'You are %s, remembering that this is all your own fault: a long embarrassed "ah" sliding '
                             'down, then one tiny, guilty word.' % STAR),
    'regret': ('animated', NATURAL + 'You are %s, first proud of your own generosity, warm and noble, then the voice collapses '
                           'into bitter, furious self-pity on the last word.' % STAR),
    'deflated': ('animated', NATURAL + 'You are %s, utterly defeated: a huge sigh, then a low, aching, sorry-for-himself '
                             'lament, dragging on the last word as if it hurt.' % STAR),
    # (2026-12-17) the finale's Act II, the road: him alone in his ghost van (and a pig's ghost), "extra and expressive" (the user)
    'rehearsing': ('animated', NATURAL + 'You are %s, alone in your car, trying out the opening line of your own big entrance: '
                               'savouring each word, grand and velvety, rolling it round your mouth like a fine wine, testing how it '
                               'sounds.' % STAR),
    'bigger': ('animated', NATURAL + 'You are %s, correcting yourself: a quick impatient "no, no", then trying the announcement again '
                           'much bigger, booming, the first word stretched out long and grand, a ringmaster warming up.' % STAR),
    'announce': ('excited', NATURAL + 'You are %s, bellowing the grandest announcement of your life like a boxing-ring announcer, eyes '
                            'shut, arms in the air: the first vowel held for a whole second, "and" dragged out, the last vowel held '
                            'longest and rising, ringing to the rafters, slow and enormous, carried all the way to its end.' % STAR),
    'wince': ('animated', NATURAL + 'You are %s, wincing at something awful you just did by accident: a sharp little "ay" through '
                          'your teeth, a guilty pause, then a sheepish, heartfelt apology.' % STAR),
    'mourning': ('animated', NATURAL + 'You are %s, delivering a mock-solemn eulogy: a hand on your heart, the voice low, trembling '
                             'and theatrical, milking the grief.' % STAR),
    'fishing': ('animated', NATURAL + 'You are %s, fishing for a compliment: leaning in close, intimate and coy, eyebrows raised, '
                            'the voice dropping low and confidential.' % STAR),
    'smug': ('animated', NATURAL + 'You are %s, utterly pleased with yourself: a contented purr, slow and satisfied, a little smile '
                         'you can hear.' % STAR),
    # Act IV, the party
    'basking': ('animated', NATURAL + 'You are %s, walking into a party as the whole room roars: eyes shut, basking in it, hushed and '
                            'thrilled, then gushing with delight on the word MISSED.' % STAR),
    'greeting': ('animated', NATURAL + 'You are %s, the host working his own party: arms wide, delighted, calling out to old friends '
                             'over the noise, warm and loud, laughing, then a quick, dry, polite aside.' % STAR),
    'ringmaster': ('excited', NATURAL + 'You are %s, at the microphone of a packed arena, introducing the headline act like a boxing-ring '
                              'announcer: huge, thrilled, rolling the words, building and building, and the last words ROARED out, long '
                              'and proud, carried all the way to their end.' % STAR),
    'teasing': ('animated', NATURAL + 'You are %s, alone in the spotlight with the whole arena silent: slow, grand and sure the answer is '
                            'you, a delicious pause, then the last words dropped low with a smile.' % STAR),
    'crushed': ('animated', NATURAL + 'You are %s, finding out in front of everybody that they did not come for you: a tiny, puzzled, '
                            'heartbroken question, clearly voiced.' % STAR),
    # (2026-12-22, the user's notes on draft 2)
    # (2026-12-23, the user: his entrance "really stale and his line for that is very bland and doesn't have emotion") the two entrances, a
    # feeling a part (PARTS)
    'arena': ('excited', NATURAL + 'You are %s, a native Mexican showman walking on stage: a big, warm, deep, natural "buenas noches" to the whole house, '
                         'said the way any Mexican says it, quick and clean, nothing stretched, falling at the end.' % STAR),
    'missme': ('excited', NATURAL + 'You are %s, arms flung wide before ten thousand fans, laughing with joy, teasing them at the top of your voice, '
                          'begging for the roar: playful, breathless, hungry for love, the voice leaping up high on the last words.' % STAR),
    'stuckpolite': ('animated', NATURAL + 'You are %s, stuck fast in a tiny window with an audience watching, pretending nothing is wrong: bright, '
                                'sing-song, over-polite, a nervous little laugh hiding in it.' % STAR),
    'heave': ('excited', NATURAL + 'You are %s, stuck fast in a tiny window and heaving with all your strength: teeth gritted, the voice squeezed, '
                         'shaking and rising with the effort, every word pushed out.' % STAR),
    'burstout': ('excited', NATURAL + 'You are %s, at last tearing free into the spotlight: a triumphant, operatic ROAR, the last word enormous, '
                            'stretched and glorious.' % STAR),
    'hushed': ('animated', NATURAL + 'You are %s, a star stopping his assistant just before the show: a quick, urgent, fussy stage whisper, with your '
                           'real voice in it, scandalised that anyone would let you simply walk in.' % STAR),
    'savour': ('animated', NATURAL + 'You are %s, about to do your favourite thing in the world: low, thrilled, savouring every syllable, a wicked '
                           'grin growing in the voice.' % STAR),
    'incredulous': ('excited', NATURAL + 'You are %s, watching somebody absurd being waved in ahead of you: the first word a shrill, disbelieving '
                               'squawk, then a wounded, spluttering protest that climbs and cracks on the last word.' % STAR),
    'thunder': ('excited', NATURAL + 'You are %s, insulted at the door of your own party: chest out, slow, thunderous and theatrical, every word a '
                           'hammer blow, shaking with wounded pride.' % STAR),
    'cracking_up': ('excited', NATURAL + 'You are %s, shouting that they cannot start without you: furious, desperate, the voice climbing and '
                               'breaking with hurt.' % STAR),
    # (2026-12-23, the user: "the no no no no line doesn't work, just make him say something"; the first "NO" "sounds like a woman"): whole lines, his own
    # pitch, nothing howled
    'robbed': ('animated', NATURAL + 'You are %s, a seagull just stole your ticket out of your hand: a deep, booming, outraged shout after it, chest voice, '
                           'then a wounded, indignant complaint, as if the bird had insulted you personally.' % STAR),
    'adored': ('animated', NATURAL + 'You are %s, sure that an angry crowd shouting at you is shouting because it adores you: warm, gracious, deep and '
                           'pleased with yourself, waving them down, then kindly, like doing them a favour.' % STAR),
    'gloatsee': ('animated', NATURAL + 'You are %s, proven right in front of the doorman who threw you out: one long, sweet, sing-song word, sliding up, '
                             'smiling.' % STAR),
    'gloattold': ('animated', NATURAL + 'You are %s, proven right in front of the doorman who threw you out: slow, delicious, unbearably smug, leaning hard on '
                              '"told", a chuckle under it.' % STAR),
    'overjoyed': ('excited', NATURAL + 'You are %s, bursting through the doors of the greatest party of your life with your arms flung wide: '
                             'a huge, overjoyed greeting in Spanish BELLOWED to the whole room, the open vowels rolled out loud, "no" the '
                             'highest and longest, falling to the end of "ches".' % STAR),
    'cracking': ('animated', NATURAL + 'You are %s, reading in front of a packed room that tonight is not about you: a stunned, wounded '
                             'question, the voice climbing and cracking on the last word as your heart breaks.' % STAR),
    'heartfelt': ('animated', NATURAL + 'You are %s, looking at four old friends and swallowing your pride: a breath, then quiet, low, warm and '
                              'completely sincere, no show in it at all, leaning gently on "is".' % STAR),
    'relishing': ('excited', NATURAL + 'You are %s, at the microphone of a packed arena, introducing the drummer like a boxing-ring announcer: '
                             'huge and thrilled at first, then dropping low and wicked, relishing every word of the weapon they are all too '
                             'familiar with, a pause, and then his name ROARED at the top of your voice, long and proud.' % STAR),
    'confiding': ('animated', NATURAL + 'You are %s, at the microphone of a packed arena, leaning in to share a little secret about the '
                              'singer: amused, quick and gossipy, a grin in the voice, a pause, then a warm, impressed "nice basement", stated '
                              'as a fact, the pitch falling at the end.' % STAR),
    'name': ('excited', NATURAL + 'You are %s, a boxing-ring announcer roaring the name of the champion to a packed arena: huge, proud, '
                         'certain, the first syllable the highest, falling to the end. It is an announcement, never a question.' % STAR),
    'order': ('excited', NATURAL + 'You are %s, on a stage, ordering your old friends up to join you: a loud, joyful COMMAND shouted across the '
                          'room, "up" the highest and strongest, the pitch falling hard on "here". It is an order, never a question.' % STAR),
    'suave': ('animated', NATURAL + 'You are %s, sliding up to two ladies at a bar, sure that you are irresistible: low, velvety, purring '
                          'and slow, an eyebrow raised, the last word trailing off like silk.' % STAR),
    'fond': ('animated', NATURAL + 'You are %s, sharing a drink with an old enemy who has become a friend: tired, warm and amused, a '
                         'chuckle under the words, then a playful shrug of a question.' % STAR),
    'grudging': ('animated', NATURAL + 'You are %s, finally paying an old rival the compliment you owe him: a shy, reluctant start, a '
                             'pause, then honest, warm and proud, leaning on the word VERY.' % STAR),
    'scheming': ('animated', NATURAL + 'You are %s, spotting a door you are not allowed through: short, low and mischievous, a grin you '
                             'can hear.' % STAR),
    'singing': ('excited', NATURAL + 'You are %s, SINGING a mariachi song at the top of your voice in your car: belting it out, '
                           'the long "ay" notes held and swooping, full of joy and vibrato, terribly over the top.' % STAR),
    'furious': ('excited', NATURAL + 'You are %s, yelling out of your car window at someone who just cut you off: outraged, '
                           'indignant, the voice cracking with fury, and cut off mid-insult on the last word.' % STAR),
    'sulky': ('animated', NATURAL + 'You are %s, sulking after being overtaken: a scornful puff of air, then a jealous, grumpy grumble, '
                          'clearly voiced, never whispered, the pitch dropping on "off".' % STAR),
    'nervous': ('animated', NATURAL + 'You are %s, as your car starts to sputter: a nervous laugh in the voice, making light of it, '
                            'trying to sound unworried and failing.' % STAR),
    'pleading': ('animated', NATURAL + 'You are %s, begging a dead engine to start: urgent and coaxing, each "come on" more '
                             'desperate and higher than the last.' % STAR),
    'uneasy': ('animated', NATURAL + 'You are %s, as the ground starts to shake: a small, worried, uncertain question, the voice '
                           'going up.' % STAR),
    'dazed': ('animated', NATURAL + 'You are %s, just flung through the air and still in one piece: winded and shaky, out of breath, '
                          'a weak, wobbly, grateful thank-you.' % STAR),
    'awed': ('animated', NATURAL + 'You are %s, seeing the most magnificent sight of your life: breathless awe on the first words, a '
                         'long pause, then rich, grand approval on the last word.' % STAR),
    'overdead': ('animated', NATURAL + 'You are %s, the last guardian, standing over somebody brave whom you have just killed. Low, quiet and solemn, with respect and a little sorrow; '
                 'unhurried, never sleepy, every word clear, the voice settling DOWN at the end of each sentence. No shouting, no laugh.' % STAR),
    'resolute': ('animated', 'You are %s, and you have made up your mind. Cold, controlled and matter-of-fact: low, level and steady, '
                             'unhurried, every word deliberate and given the same quiet weight, a decision already taken and simply '
                             'stated. No theatrics, no rising drama, no shouting, no anger in the voice: certainty.' % STAR),
}

# (2026-10-05, the user: "some lines currently sound jumbled or poorly articulated... clear pronunciation, clean separation
# between words, natural pacing, strong diction, no mumbling, no words running together; preserve his personality") Lines
# Whisper misheard or was unsure of in the built set (tools/voice_clarity.py: "scar" heard "car", "beat" heard "be", "Kneel"
# heard "Neil", "ME" heard "Emi", the serpents' names dropped...), retaken with CLARITY added to their direction, a cooler
# sampling, and picked for the words first and Whisper's certainty of each next (pick).
CLARITY = (' Above all, say every word clearly and completely: crisp consonants, each word separate and distinct, never mumbled, '
           'never swallowed, never two words run together; a natural, unrushed pace.')
CLEAR_GEN = {'temperature': 0.8}
CLEAR = {'p4_mistake', 'p3_new', 'p3_charm6', 'charm8', 'ranged0', 'vendor_fraud', 'vendor_inspect', 'lowhp0',
         'charm0', 'p4_aliento', 'p4_serpientes', 'p3_laser', 'p4_tzompantli', 'p4_beso', 'p4_mano'}
# the directions every line was taken with before the rework: lines not in FRESH keep them (so they are not taken again)
OLD_DIRECTION = {
    "shout": (
        "excited",
        "SHOUT with explosive fury, like a passionate, theatrical Spanish movie star: loud, intense, the words in capitals hit hardest."
    ),
    "angry": (
        "excited",
        "Furious and indignant, like a passionate, theatrical Spanish movie star: big emotion, the words in capitals hit hardest."
    ),
    "warm": (
        "animated",
        "Speak like a passionate, theatrical Spanish movie star: smooth, warm and charming, with dramatic pauses at the ellipses."
    ),
    "smug": (
        "animated",
        "Speak like a passionate, theatrical Spanish movie star: smug, self-satisfied and seductive, with dramatic pauses at the ellipses."
    ),
    "sly": (
        "animated",
        "Speak like a passionate, theatrical Spanish movie star: sly, playful and menacing, with dramatic pauses at the ellipses."
    ),
    "pained": (
        "animated",
        "Speak like a passionate, theatrical Spanish movie star, wounded and breathless, with dramatic pauses at the ellipses."
    ),
    "sad": (
        "animated",
        "Speak like a passionate, theatrical Spanish movie star, heartbroken and tragic, almost crying, with long dramatic pauses."
    ),
    "surprised": (
        "animated",
        "Speak like a passionate, theatrical Spanish movie star, in shocked disbelief, with dramatic pauses."
    ),
    "drunk": (
        "animated",
        "Speak like a passionate, theatrical Spanish movie star, drunk and slurring, wobbly and indignant."
    ),
    "cold": (
        "animated",
        "Speak like a passionate, theatrical Spanish movie star: cold, quiet and deadly serious, low and slow, with a long dramatic pause at the ellipsis."
    ),
    "evil": (
        "animated",
        "Speak like a passionate, theatrical Spanish movie star: low, slow and dangerous, savouring every word like a villain who has just remembered his power, with long dramatic pauses at the ellipses, stretching the long vowels."
    ),
    "contempt": (
        "animated",
        "Speak like a passionate, theatrical Spanish movie star: seething with quiet contempt, offended to the core, slow, with dramatic pauses at the ellipses."
    )
}

# the lines taken with the new, more human delivery (the user, 2026-10-04: this session's new lines only; every phase-four
# line is in it too: they are all taken again, see after LINES)
FRESH = set(['weak', 'qte_broken', 'intro', 'felt', 'notstyle', 'p3_hurt', 'p3_noise', 'p3_power', 'upgrade', 'qte_strong', 'qte_weak', 'qte_crush', 'qte_slip', 'qte_quick', 'qte_slow', 'tango_good', 'tango_bad', 'duel_good', 'duel_bad', 'p3_sombrero', 'p3_volcan', 'p3_calaveras', 'p3_swing'])

# sampling: a little warmer than the model's default (0.9), and each take a little different (voice_modal varies it)
GEN = {'temperature': 1.0}

# line -> (text, mood). The text is directed: capitals are stressed, an ellipsis is a pause (one at most, and
# only where a pause belongs: too many and he reads word by word); the bubble shows it as written. No scream:
# the roars under it do that job better than a voice can.
LINES = {
    # ---- the transformation (on the ground)
    'bleed':     ("Heh heh... You made me BLEED, amigo.", 'pained'),
    'enough':    ("Okay, OKAY. Enough playing around.", 'smug'),
    'salt':      ("A little bit of salt...", 'warm'),
    'golden':    ("Mmm, and nice and GOLDEN!", 'warm'),
    # ---- El Coliseo Papa
    'listos':    ("ARE YOU READY?!", 'shout'),
    'musica':    ("MUSIC, MAESTRO!!!", 'shout'),
    'maestro':   ("Maestro? ...MAESTRO?!", 'surprised'),
    'despierten': ("WAKE UP, you lazy bums! We have an AUDIENCE!", 'angry'),
    'momentito': ("One moment, amigo. Just ONE moment.", 'warm'),
    'ay':        ("Oh, NO!!!", 'surprised'),
    'gordo':     ("YOU TOO, GORDO!!!", 'angry'),
    'apology':   ("My apologies, amigo. Such POOR hospitality... making my guest wait like that.", 'warm'),
    'resume':    ("Now, where were we?", 'sly'),
    # ---- the fight (his old lines, in English now)
    'salud':     ("CHEERS, amigo!!!", 'shout'),
    'intro':     ("Nobody sees my bald head and LIVES to tell!", 'angry'),
    # (2026-12-26, the user: something of his that says why everybody in the fight is worth the same) as it starts, his light going over them
    'weak':      ("What's wrong, amigo? Feeling... weak?", 'smug'),
    'taunt0':    ("I am going to make TACOS out of YOU!", 'sly'),
    'taunt1':    ("My bald head shines BRIGHTER than your FUTURE!", 'smug'),
    'taunt2':    ("Come HERE, coward!!!", 'angry'),
    'taunt3':    ("This is PURE SALSA!", 'sly'),
    'keys':      ("Where did I leave the keys? AH! Here!", 'surprised'),
    'handle':    ("One little sip for the road...", 'sly'),
    'ram':       ("MAKE WAY!!!", 'shout'),
    'again':     ("AGAIN!!!", 'shout'),
    'reverse':   ("And in REVERSE!!!", 'shout'),
    'stumble':   ("Who moved the FLOOR?", 'drunk'),
    'stolen':    ("HEY!!! MY VAN!!!", 'angry'),
    'phase':     ("NOW I am REALLY MAD!!!", 'angry'),
    'death':     ("My hair... my beautiful HAIR...", 'sad'),
    'kick':      ("HERE IT COMES!!!", 'shout'),
    'bail':      ("THIS is my STOP!!!", 'shout'),
    'door':      ("Mind the DOOR!", 'sly'),
    'meteor':    ("It's RAINING POTATOES!!!", 'shout'),
    'catch':     ("CATCH!!!", 'shout'),
    'foil':      ("My TINFOIL!!! You ANIMAL!", 'angry'),
    'grab':      ("Gotcha, amigo.", 'sly'),
    'torch':     ("Nice and golden...", 'warm'),
    'season':    ("And a PINCH of salt!", 'sly'),
    'toss':      ("ON THE GRILL!!!", 'shout'),
    'dodge':     ("HA! You didn't even TOUCH me!", 'smug'),
    'burrito':   ("One burrito, TO GO!", 'sly'),
    'borracho':  ("I'm FINE!!! I'm FINE!!!", 'drunk'),
    'haymaker':  ("I TOLD you I was FINE!!!", 'drunk'),
    'brick':     ("You drive, I HIT.", 'sly'),
    'qte0':      ("Your last supper, amigo.", 'sly'),
    'qte1':      ("LAST CALL!!! Open WIDE!", 'shout'),
    'qte2':      ("MASHED TOURIST!!!", 'shout'),
    'qte_broken': ("AY!!! My BACK! My poor BACK!", 'pained'),
    'gravity':   ("EVERYTHING revolves around the POTATO!!!", 'shout'),
    'echoes':    ("The THREE CHEFS!!!", 'shout'),
    # ---- phase one's own (2026-12-26): the order he rings on his bell, the spit, the two salsas
    'orden':     ("ORDER UP!!!", 'shout'),
    'trompo':    ("Al PASTOR!!!", 'shout'),
    'trompo_ow': ("HEY!!! Not my TROMPO!!!", 'pained'),
    'salsa_pick': ("Red... or GREEN, amigo?", 'sly'),
    'salsa_red': ("RED!!!", 'shout'),
    'salsa_green': ("GREEN!!!", 'shout'),
    # ---- the Taco Truck: Papon the Taquero (him in disguise), said as speech.papon.boss2.vendor_*
    'vendor_order0': ("Coming RIGHT up!", 'warm'),
    'vendor_order1': ("It's coming out RIGHT now!", 'warm'),
    'vendor_order2': ("But of COURSE, amigo!", 'warm'),
    'vendor_closed': ("No more TACOS tonight! Come back at SUNRISE, amigos.", 'warm'),
    'vendor_dawn': ("Good MORNING, amigos! Who's HUNGRY?", 'warm'),
    'vendor_serve0': ("ENJOY your meal!", 'warm'),
    'vendor_serve1': ("Here you go, amigo!", 'warm'),
    'vendor_serve2': ("Enjoy it, my friend!", 'warm'),
    'vendor_inspect': ("A coupon? Let me see, let me SEE...", 'warm'),
    'vendor_suspicious': ("Hmm... this does NOT look right.", 'sly'),
    'vendor_fraud': ("A FAKE coupon?! FRAUD!!! NOBODY steals MY tacos!", 'angry'),
    # the truck scene (2026-12-24, BossState.TRUCK), the coupon to the leap; truck_chef is the little one's (SMALL)
    'truck_look':    ("A coupon? Let me see...", 'warm'),
    'truck_where':   ("Paponcito... where did you get this?", 'sweet'),
    'truck_fraud':   ("...FRAUD!!!", 'scream'),
    'truck_who':     ("Do you even know who I AM?!", 'outrage'),
    'truck_well':    ("...Well. Yes.", 'caught'),
    'truck_manager': ("...AND the MANAGER!!!", 'triumph'),
    # the tequila (2026-12-24, BossState.CHUG, ROAR): the whole bottle later, at the wrong one of three of you
    'tequila_lives': ("NOBODY cheats my truck... and LIVES to tell the TALE!!!", 'threat'),
    'truck_chef':    ("...¿el chef?", 'timid'),
    'vendor_exposed': ("Heh. Heh heh. Heh.", 'sly'),
    'vendor_unmask': ("You want the TRUTH? HERE is the truth!", 'angry'),
    'vendor_realize': ("Wait. No... DON'T LOOK!", 'surprised'),
    'vendor_rage': ("WHAT ARE YOU LOOKING AT?!", 'shout'),
    # ---- new: his charm in the coliseum (phase-two taunts and reactions)
    'charm0':    ("Come, amigo. DANCE with me.", 'sly'),
    'charm1':    ("Listen to them. They LOVE me.", 'smug'),
    'charm2':    ("Ay, you are making me sweat, and I am ALREADY baked.", 'warm'),
    'charm3':    ("Every great potato needs a WORTHY audience.", 'smug'),
    'charm4':    ("Do not worry. I will make this quick... and BEAUTIFUL.", 'sly'),
    'charm5':    ("OLÉ!!!", 'shout'),
    'hit0':      ("AH!!! Not the FACE!", 'pained'),
    'hit1':      ("You will PAY for that, in TACOS.", 'angry'),
    'landed0':   ("Gracias, gracias. You are TOO kind.", 'smug'),
    'landed1':   ("And the crowd goes WILD!!!", 'shout'),
    # phase three: half health, the band's song is not his style; he takes the guitar and shows them
    'notstyle':  ("This is NOT my style! Who do you think I am?!", 'angry'),
    'realplay':  ("Let me show you how to REALLY play.", 'sly'),
    'gimme':     ("Give me THAT.", 'angry'),
    'mystyle':   ("THIS... is more my style. Learn, muchachos.", 'smug'),
    'go':        ("What are you WAITING for?! GO!!!", 'shout'),
    'dance':     ("Now... let's DANCE.", 'cold'),
    'felt':      ("Mmm... I haven't felt like this in a long time.", 'menace'),
    # (2026-10-04) the knockback: beaten, getting up; the noise of the band in his ears; the power after the ascension;
    # the car before he crushes it
    'p3_hurt':   ("Ugh... okay. That one hurt.", 'pained'),
    'p3_noise':  ("What... what is that noise?", 'contempt'),
    'p3_power':  ("Whoa. Whoa, whoa... so much power.", 'surprised'),
    'upgrade':   ("You know what? It's about time I gave this thing an upgrade.", 'menace'),
    # the QTEs: his charm while he has you (the squeeze reacts to how you mash)
    'qte_strong': ("Ay! You're stronger than you look, amigo!", 'surprised'),
    'qte_weak':  ("Shh, shh... just let it happen.", 'sly'),
    'qte_crush': ("Like an avocado!", 'shout'),
    'qte_slip':  ("You slippery little potato!", 'angry'),
    'qte_quick': ("Ooh, quick hands, amigo.", 'smug'),
    'qte_slow':  ("Too slow, amigo!", 'smug'),
    'tango_good': ("Ooh, you can dance, amigo!", 'smug'),
    'tango_bad': ("Two left feet, amigo. Two left feet.", 'smug'),
    'duel_good': ("Not bad, amigo. Not bad at all!", 'surprised'),
    'duel_bad':  ("Is that a guitar, or a broom?!", 'smug'),
    # the ascension: in pain, the wings tearing out of his back
    'groan1':    ("Nnngh... hhhAAAGH... AAAAAGH!", 'pained'),
    'groan2':    ("Hhhhh... HAAAAAAGH!!!", 'pained'),
    'ascend':    ("RRRAAAAAAAAAAAGH!!!", 'shout'),
    # ---- Ascended Papon's fight (phase three): a demigod's moves, his charm, the crowd in the palm of his hand
    'p3_combo':  ("Feel these GUNS, amigo!", 'smug'),
    'p3_flash':  ("Too SLOW!", 'smug'),
    'p3_comet':  ("From the HEAVENS, amigo!!!", 'shout'),
    'p3_laser':  ("Look into my EYES, amigo.", 'sly'),
    'p3_solar':  ("BEHOLD... the SUN of my ancestors!!!", 'shout'),
    'p3_hide':   ("Hide, hide, little potato. The sun sees EVERYTHING.", 'sly'),
    'p3_mariachi': ("Maestro! Something with a little more FIRE!", 'shout'),
    'p3_duel':   ("A DUEL, amigo! Guitar against guitar! Let the crowd decide!", 'shout'),
    'p3_duel_won': ("And THAT... is how a legend plays.", 'smug'),
    'p3_duel_lost': ("Impossible... They cheer for YOU?!", 'surprised'),
    'p3_squeeze': ("Come here. Let me SQUEEZE you like an avocado.", 'sly'),
    'p3_pinata': ("Who wants CANDY?!", 'shout'),
    'p3_braziers': ("Light up my COLISEUM!!!", 'shout'),
    'p3_nova':   ("Feel the heat of a THOUSAND suns... baked into ONE potato!!!", 'shout'),
    'p3_siesta': ("Ay... even a god needs a SIESTA...", 'pained'),
    'p3_nitro':  ("Get in, amigo! Oh, wait... you are the ROAD.", 'sly'),
    'p3_tango':  ("Now you DANCE for me.", 'sly'),
    'p3_charm0': ("LOUDER! I cannot hear my FANS!", 'shout'),
    'p3_charm1': ("They came to see a GOD tonight, amigo. Not you.", 'smug'),
    'p3_charm2': ("Every star needs a little background dancer.", 'sly'),
    'p3_charm3': ("Smile for the cameras, amigo. This is your LAST show.", 'sly'),
    'p3_charm4': ("Feel that? THAT is what perfection feels like.", 'smug'),
    'p3_charm5': ("Who is your favorite potato?! SAY IT!!!", 'shout'),
    'p3_hit0':   ("Ay! Careful with the MERCHANDISE!", 'pained'),
    'p3_hit1':   ("You DARE touch a demigod?!", 'angry'),
    'p3_landed0': ("Did you see that?! Did EVERYBODY see that?!", 'shout'),
    'p3_landed1': ("Thank you, thank you. I am here all NIGHT.", 'smug'),
    'p3_low':    ("No, no, no... the show must go ON!", 'angry'),
    # (2026-10-04) his new moves
    'p3_sombrero': ("Hats off to the champion... that's me!", 'shout'),
    'p3_volcan': ("Even the earth dances for me!", 'shout'),
    'p3_calaveras': ("My ancestors would love to meet you, amigo.", 'sly'),
    'p3_swing':  ("Swing... swing... and break!", 'shout'),
    # ---- 2026-10-04: more of him. Phase two's entrance is the showman's ("my coliseum, they all came for ME");
    # phase three is the ascended potato god, done playing
    'welcome':   ("WELCOME... to MY COLISEUM!!!", 'shout'),
    'p3_god':    ("No more games, amigo. Behold... the POTATO GOD.", 'evil'),
    'p3_out':    ("Out with the OLD...", 'cold'),
    'p3_new':    ("...and in with the NEW.", 'smug'),
    # his reactions to what you do (any phase; PaponBossEntity.react picks a variant, never the same twice running)
    'stolen1':   ("My VAN?! Get OUT of my van!!!", 'angry'),
    'stolen2':   ("Hey, HEY! Who gave YOU the keys?!", 'angry'),
    'stolen3':   ("That van is a FAMILY heirloom, amigo!", 'surprised'),
    'sky_stolen0': ("My SKYLINE?! Nobody drives the Skyline but ME!", 'angry'),
    'sky_stolen1': ("Careful! That is a COLLECTOR'S ITEM!", 'surprised'),
    'runover0':  ("You hit me... with my OWN van?!", 'surprised'),
    'runover1':  ("I have NO insurance, amigo!!!", 'angry'),
    'runover2':  ("Hit and RUN?! In front of my FANS?!", 'angry'),
    'honk0':     ("Do NOT honk at me!", 'angry'),
    'honk1':     ("Beep beep YOURSELF, amigo!", 'sly'),
    'vangone':   ("Where is my VAN?! Who took my VAN?!", 'surprised'),
    'shield0':   ("A shield? How CUTE.", 'smug'),
    'shield1':   ("Hiding behind a pot lid, amigo?", 'sly'),
    'ranged0':   ("Arrows? From ALL the way over there? COWARD!", 'angry'),
    'ranged1':   ("Come closer and say that to my FACE!", 'angry'),
    'snack0':    ("A snack break? In the middle of MY show?!", 'surprised'),
    'snack1':    ("Chew FASTER, amigo!", 'sly'),
    'mytaco':    ("Are you eating MY tacos?! In front of ME?!", 'angry'),
    'potion':    ("Drink up, amigo. You will NEED it.", 'sly'),
    'lowhp0':    ("Ay, you look TIRED, amigo.", 'smug'),
    'lowhp1':    ("Do not die yet! The crowd paid for the WHOLE show!", 'sly'),
    'kill0':     ("Another one for the GRILL!", 'shout'),
    'kill1':     ("Rest in PEACE... and in SALSA.", 'salsa'),
    # what he says over somebody he has killed, by phase (PaponBossEntity.KILLS; 2026-12-28)
    'kill_p1_0': ("Order UP! One fool, extra crispy!", 'shout'),
    'kill_p1_1': ("That is what FRAUD gets you.", 'angry'),
    'kill_p1_2': ("Gerbin! Clean-up, in front of the truck!", 'shout'),
    'kill_p1_3': ("No coupon, no tacos, no PULSE.", 'smug'),
    'kill_p1_4': ("Kitchen is CLOSED, amigo.", 'smug'),
    'kill_p1_5': ("You should have TIPPED.", 'sly'),
    'kill_p1_6': ("And I did that DRUNK!", 'smug'),
    'kill_p1_7': ("NEXT in line, please!", 'warm'),
    'kill_p2_0': ("And the crowd... goes... WILD!", 'shout'),
    'kill_p2_1': ("Somebody sweep that off my SAND!", 'smug'),
    'kill_p2_2': ("Maestro! Something SAD for our guest.", 'sly'),
    'kill_p2_3': ("Thank you, thank you! I am here ALL night!", 'warm'),
    'kill_p2_4': ("Hmph. Needed more SALT.", 'smug'),
    'kill_p2_5': ("You were only the APPETIZER.", 'sly'),
    'kill_p2_6': ("MASHED! The classics never fail.", 'warm'),
    'kill_p2_7': ("Do not boo them. They did their... best.", 'sly'),
    'kill_p3_0': ("You looked at the sun. The sun looked BACK.", 'smug'),
    'kill_p3_1': ("Even the sun goes down. You went FASTER.", 'sly'),
    'kill_p3_2': ("THAT is my style. Learn it in the next life.", 'smug'),
    'kill_p3_3': ("Kneel to a god, or lie down. It is the same.", 'smug'),
    'kill_p3_4': ("Out of tune. Out of TIME.", 'sly'),
    'kill_p3_5': ("I had not even started the second VERSE.", 'smug'),
    'kill_p3_6': ("Ashes. That is all there was to you.", 'angry'),
    'kill_p3_7': ("You danced with a god. Be PROUD.", 'warm'),
    'kill_p4_0': ("Rest now. The dead keep good company.", 'overdead'),
    'kill_p4_1': ("You are not the one. Not yet.", 'overdead'),
    'kill_p4_2': ("The throne stays empty.", 'overdead'),
    'kill_p4_3': ("Another candle goes out.", 'overdead'),
    'kill_p4_4': ("La luna saw it all. She looked away.", 'overdead'),
    'kill_p4_5': ("I will lay marigolds for you.", 'overdead'),
    'kill_p4_6': ("Get up, champion. The world is still waiting.", 'overdead'),
    'kill_p4_7': ("Do not be ashamed. Few have come this far.", 'overdead'),
    'totem':     ("A TOTEM?! CHEATER!!!", 'angry'),
    'high0':     ("Get DOWN from there!", 'angry'),
    'high1':     ("You think you can fly? I INVENTED flying!", 'smug'),
    'kite0':     ("Where are you GOING? The show is HERE!", 'wherego'),
    'kite1':     ("Running away? There ARE no exits, amigo.", 'sly'),
    'miss0':     ("Stand STILL, you slippery little potato!", 'angry'),
    'miss1':     ("Ay, you dance better than my BAND!", 'warm'),
    'bighit':    ("OOF! Okay... THAT one I felt.", 'pained'),
    'qte_escape': ("You SLIPPERY little...!", 'angry'),
    # more variations: phase two's showman
    'charm6':    ("Welcome to MY house, amigo. Wipe your feet.", 'smug'),
    'charm7':    ("Look at all these people... and every SINGLE one came for ME.", 'smug'),
    'charm8':    ("Wave to the cameras, amigo! Oh, sorry... they are all pointed at ME.", 'sly'),
    'charm9':    ("SOLD OUT! Every night! Because of ME!", 'shout'),
    'landed2':   ("Did you SEE that?! Replay! REPLAY!", 'shout'),
    'landed3':   ("Encore? For you, amigo... ANYTHING.", 'encore'),
    'hit2':      ("Hey! Not in front of my PUBLIC!", 'angry'),
    'hit3':      ("Lucky shot! The crowd did not even SEE it!", 'angry'),
    # and phase three's god
    'p3_charm6': ("Kneel, amigo. Even the sun bows to me now.", 'cold'),
    'p3_charm7': ("I was a chef. Now... I am a GOD.", 'evil'),
    'p3_charm8': ("No more games. No more tacos. Only the END.", 'cold'),
    'p3_charm9': ("Pray, little mortal. Pray to the POTATO.", 'evil'),
    'p3_landed2': ("THAT is the difference... between a man and a GOD.", 'cold'),
    'p3_landed3': ("FEEL my power!!!", 'shout'),
    'p3_hit2':   ("You scratched a god. How... BRAVE.", 'contempt'),
    'p3_hit3':   ("Impressive. It changes NOTHING.", 'cold'),
    # ---- phase four, the Final Guardian (reworked twice on 2026-10-04; this take: the user wanted every line deeper, more
    # emotion, flowing like real sentences, the screams screamed; and his story: the last guardian of the world, keeping the
    # throne warm for ten thousand years for the champion the potato prophecy promised, the one strong enough to take it and
    # look after the world; Moctezuma, who saw a god in Cortes and gave his throne away). Written as speech: whole sentences,
    # few capitals, an ellipsis only where he really stops.
    # the fall: wounded, out of breath, the stands dead silent
    'p4_scar':   ("Huh... it reopened, didn't it.", 'wounded'),
    'tale_howgot': ("Do you want to know how I got this scar?", 'scartale'),
    'p4_ignis':  ("He gave it to me, a long time ago. I remember he did a little damage... but nothing notable.", 'grave'),
    'p4_met':    ("I assume you two have met before, no?", 'dry'),
    # (2026-12-24, scenes 5 to 7 of docs/FIGHT_CUTSCENES_HANDOFF.md) of Ignis, whose head it is; and the coupon he called a fraud
    'tale_askme': ("Did he say anything about me?", 'backhand'),
    'tale_ofcourse': ("Of course he did. He can't keep my name out of his mouth.", 'ofcourse'),
    'tale_coupon': ("I knew it was real, the moment I saw it. I had to see... if YOU were.", 'warm'),
    'last_dance': ("One last dance, amigo.", 'amigo'),
    # his death
    'death_notyet': ("No... not yet... I can still...", 'spent'),
    'death_itsyou': ("So... it really is true. It's YOU.", 'itsyou'),
    'death_warrior': ("The warrior... from the prophecy.", 'awed'),
    'death_waited': ("All those centuries, I kept it warm... for YOU.", 'foryou'),
    'death_time': ("Then my time is over.", 'myend'),
    'death_guardian': ("But the world can't be without a guardian. Not even for a...", 'warning'),
    'death_begun': ("No... it has already started.", 'itbegan'),
    'death_hurry': ("HURRY! The world is out of BALANCE!", 'hurry'),
    'death_take': ("The throne! Take the THRONE!", 'hurry'),
    'death_suits': ("It suits you.", 'suits'),
    'death_play': ("Maestro... play me something.", 'askssong'),
    'death_one': ("You know... the one.", 'youknow'),
    'death_go': ("GO!!!", 'shout'),          # (the end of `go`, cut out of it: tools/gen_boss_voice.py cut_go)
    'death_fine': ("Don't cry. We'll be fine.", 'comfort'),
    'death_warm': ("Keep it warm for me...", 'warmseat'),
    'death_amigo': ("Amigo.", 'sincere'),
    # scene 8 (2026-12-24): after the finale; his ghost, at his own window, open for business
    'open_late': ("You're late, champion. I kept it warm.", 'host'),
    'open_real': ("Now THIS one... is real.", 'host'),
    'open_fraud': ("...Fraud.", 'verdict8'),
    'open_house': ("Ahh, who cares. Tonight... tacos are on the house.", 'host'),
    # the prophecy, walking to the middle in the fog
    'p4_years':  ("Ten thousand years, amigo. Ten thousand years I have been waiting for this moment.", 'grave'),
    'tale_throne': ("You see that throne up there? I never sat on it. Not one time.", 'grave'),
    # the throne: Moctezuma, who gave his away
    'p4_moctezuma': ("I have seen this before, you know. When the iron men came across the sea, my old friend Moctezuma looked at their captain and saw a god. The Feathered Serpent, come home at last.", 'sad'),
    'p4_gates':  ("So he opened his gates. He gave them his gold, his city, his throne... and they took everything.", 'sad'),
    'p4_mistake': ("I will not make his mistake. I will not give you my throne. If you are the one the prophecy speaks of, then you will have to take it from me.", 'resolute'),
    'p4_prophecy': ("After all this time... the prophecy might finally be fulfilled.", 'awe'),
    'p4_lunaknows': ("Ha... la luna knows it too.", 'warm'),
    # the souls
    # (2026-12-24, the user of what was here: "his voice lines dont pack a punch, like this is the final fight of their people and they have to give their souls to papon, and he just
    # says it in a monotone voice, no emotion"; and "I can feel every one of you", ten thousand years again: "too much and bad", gone.) From a broken whisper to all he has
    'soul_call': ("My brothers... my sisters. This is the last fight of our people. And I cannot win it alone.", 'callone'),
    'soul_ask':  ("Tonight, I ask you for everything. Give me your hearts! Give me your SOULS! GRANT ME YOUR STRENGTH!", 'askall'),
    # the transformation
    # (in the black, over his own heart; and his name in two halves, his eyes shut between them. "do not make him scream")
    'soul_baked': ("You know... it's not right to go into a fight half baked.", 'baked'),
    'soul_iam':  ("I am Papon.", 'iam'),
    'soul_final': ("The Final Guardian.", 'final'),
    # the bow, the serpents, the band, the muchachas, you
    'p4_bow':    ("Quetzalcóatl! Kukulcán! Come down, and meet the one who wants my throne!", 'cry'),
    # (in three since they come out of the moon one after the other, each on his name)
    'p4_quetzal': ("Quetzalcóatl!", 'god_name'),
    'p4_kukul': ("Kukulcán!", 'god_name'),
    'p4_meet':  ("Come DOWN and meet the one who wants MY throne!", 'cry'),
    'p4_talking': ("NOW... we're TALKING!", 'talk'),
    'p4_honor':  ("Señores... it has been an honor, every single night. But I need you to play one last song for me.", 'sincere'),
    'p4_muchachas': ("Hey! Where are my muchachas?", 'muchachas'),
    'p4_twirl':  ("Ha ha! I still got it!", 'gotit'),
    'p4_dance':  ("This was never a fight, amigo. It is a dance. Keep up with me... or fall.", 'dance'),
    'p4_goodtime': ("COME ON!!! SHOW ME A GOOD TIME!!!", 'cry'),
    # his moves
    'p4_martillo': ("Feel the weight of ten thousand years!", 'cry'),
    'p4_luna':   ("Luna, my love... show them your light.", 'warm'),
    'p4_gigante': ("Wake up, old friend! Rise, GIGANTE!", 'cry'),
    'p4_grieta': ("The souls are hungry tonight, amigo. Can you hear them calling you?", 'evil'),
    'p4_cierra': ("And... shut.", 'dry'),
    'p4_petalos': ("Marigolds, to guide you home!", 'joy'),
    'p4_papel':  ("Jump, duck, and dance, amigo!", 'joy'),
    'p4_velas':  ("Light a candle for yourself, amigo. You are going to need it.", 'sly'),
    'p4_danza':  ("My ancestors want to dance with you!", 'joy'),
    'p4_flechas': ("The arrows of the sun never miss!", 'cry'),
    'p4_serpientes': ("Quetzalcóatl, Kukulcán... feast!", 'cry'),
    'p4_ouroboros': ("Around and around you go, amigo. My serpents have you now, and there is no way out!", 'sly'),
    # the serpents' fire and their fusion (2026-10-05)
    'p4_aliento': ("Quetzalcóatl, Kukulcán... let them taste the fire of the old gods!", 'cry'),
    'p4_fusion': ("Brothers of stone, it is time... become ONE!", 'cry'),
    'p4_fire0':  ("Careful, amigo. They have not eaten in a thousand years.", 'sly'),
    'p4_fire1':  ("Mind the fire! It burns all the way down to the soul.", 'joy'),
    'p4_pista':  ("The floor is yours, amigo. Stay on the beat, or burn!", 'joy'),
    'p4_cempasuchil': ("Follow the marigolds, amigo. They lead the souls home. Everyone else... drowns.", 'evil'),
    'p4_castillo': ("Light the castillo! Every fiesta ends with fireworks!", 'cry'),
    'p4_salsa':  ("Uno, dos, tres... and turn!", 'joy'),
    'p4_gigante_swat': ("Batter up, Gigante!", 'joy'),
    # the dance-off: El Ultimo Tango
    'p4_tango':  ("You and me, amigo. One last tango, in front of the dead. Try to keep up!", 'joy'),
    'p4_tango_good': ("Ooh, look at those feet! Somebody has been practicing!", 'surprised'),
    'p4_tango_bad': ("No, no, no! You dance like a skeleton with no bones!", 'joy'),
    'p4_tango_won': ("And that, amigo, is how a guardian dances.", 'sly'),
    'p4_tango_lost': ("You out-danced me? Ha... maybe the prophecy is true after all.", 'awe'),
    # taunts, his hurts, his hits that land (quip picks a variant)
    'p4_charm0': ("Every year they leave me flowers. This year, I will leave some for you.", 'sly'),
    'p4_charm1': ("The dead know how to party, amigo!", 'joy'),
    'p4_charm2': ("Ten thousand years of fiestas, and you are the best one yet.", 'warm'),
    'p4_charm3': ("Don't be scared. Death is just a very long siesta.", 'sly'),
    'p4_charm4': ("Listen to them. Even the dead are cheering for me.", 'warm'),
    'p4_charm5': ("Bones don't break, amigo. They dance!", 'joy'),
    'p4_charm6': ("Ten thousand years I waited, and the prophecy sent me you? I love it.", 'joy'),
    'p4_charm7': ("The old gods are watching, amigo. Give them a show!", 'shout'),
    'p4_charm8': ("Keep up, amigo! The song doesn't wait for anybody.", 'joy'),
    'p4_charm9': ("Is this the one who will carry the world? Then show me!", 'intense'),
    'p4_charm10': ("Feel the rhythm, amigo. Left, right... and dodge!", 'sly'),
    'p4_charm11': ("My throne is right up there. Come and take it, if you can.", 'sly'),
    'p4_hit0':   ("Ay! You rattled my bones!", 'surprised'),
    'p4_hit1':   ("You can't kill what is already dead!", 'shout'),
    'p4_hit2':   ("Careful! These bones are antiques!", 'surprised'),
    'p4_hit3':   ("Yes, yes! That is the strength I have been waiting for!", 'joy'),
    'p4_hit4':   ("Good! Again! Make the prophecy proud!", 'intense'),
    'p4_landed0': ("Welcome to the other side!", 'joy'),
    'p4_landed1': ("Say hello to my ancestors for me.", 'sly'),
    'p4_landed2': ("Olé! The dead love that one!", 'joy'),
    'p4_landed3': ("You stepped on my feet, amigo. Bad idea.", 'dry'),
    'p4_landed4': ("Is that the warrior of the prophecy? Get up!", 'intense'),
    'p4_low':    ("No... not yet. The song is not over yet!", 'wounded'),
    # his fall in phase four: the prophecy fulfilled
    'p4_death':  ("So it was true... The throne is yours now, champion. Take care of them... and keep it warm.", 'sincere'),
    # (2026-10-05) phase four in stages, the user: "a major escalation and the true climax... the boss losing control"
    'p4_stage2': ("Enough! Gigante, Quetzalcóatl, Kukulcán... all of you, with me! No more holding back!", 'cry'),
    'p4_stage3': ("No... no, NO! Ten thousand years, and I will NOT fall! Not tonight! Not to YOU!", 'scream'),
    'p4_juicio': ("Then let the whole world burn with me! EL JUICIO FINAL!", 'scream'),
    'p4_juicio_end': ("Still... standing? Ha... then you really are something, amigo.", 'wounded'),
    'p4_chaos0': ("I can't hold them back anymore! The dead want you, amigo!", 'cry'),
    'p4_chaos1': ("Burn! All of it, BURN!", 'scream'),
    'p4_crush':  ("Crush them, Gigante!", 'cry'),
    # (2026-10-05) the revision pass's new moves: El Tzompantli, El Beso de la Muerte, La Mano
    'p4_tzompantli': ("Rise, skulls of the old gods! Show our guest the way down!", 'cry'),
    'p4_beso':   ("Muchachas! Give our guest a kiss... a kiss of death.", 'sly'),
    'p4_mano':   ("Gigante! Bring them to me!", 'cry'),
    # (2026-12-14) the finale's Act I (docs/FINALE.md): his ghost at his own ofrenda, the FINALE ticket. (2026-12-17) Every line
    # his own; rewritten and retaken with feeling, one feeling a line (the panic and the keys apart, a beat between), PADDED
    # so no last word is cut, finale_master
    'finale_entrance': ("One moment, please! ...I'm making... an ENTRANCE!", 'strained'),
    'finale_applause': ("Oh, thank you! Thank you! Please... no applause.", 'showman'),
    'finale_dead': ("Huh... I'm dead.", 'realising'),
    'finale_fantastic': ("...And I STILL look fantastic!", 'vain'),
    'finale_candle': ("A candle? For ME? Oh... you shouldn't have!", 'touched'),
    'finale_effect': ("It happens. I have that effect on people.", 'aside'),
    'finale_ticket': ("Oh? A ticket... for me?", 'flattered'),
    'finale_without': ("The FINALE?! ...Without ME?!", 'outraged'),
    'finale_autographs': ("Wait! Come back! Autographs are FREE today!", 'calling'),
    'finale_fan': ("You stayed! ...A TRUE fan.", 'adoring'),
    'finale_time': ("Wait... what time is it?", 'dawning'),
    'finale_late': ("Ay, Dios mío! I'm going to be LATE!", 'panic'),
    'finale_keys': ("The keys, the keys... where are the KEYS?!", 'frantic'),
    'finale_right': ("...Ah. Right.", 'sheepish'),
    'finale_generous': ("So generous of me... So STUPID.", 'regret'),
    'finale_rental': ("...I should have given them a rental.", 'deflated'),
    # (2026-12-17) Act II, the road (docs/FINALE.md §6)
    'finale_rehearse1': ("Ladies and gentlemen...", 'rehearsing'),
    'finale_rehearse2': ("No, no. LADIES... and gentlemen...", 'bigger'),
    'finale_rehearse3': ("LAAADIES AND GENTLEMEEEN!", 'announce'),
    'finale_sorry': ("Ay. ...Lo siento, amigo.", 'wince'),
    'finale_young': ("He was so young.", 'mourning'),
    'finale_delicious': ("...Smelled delicious, though.", 'aside'),
    'finale_gorgeous': ("...Still gorgeous.", 'vain'),
    'finale_honestly': ("Tell me honestly.", 'fishing'),
    'finale_iknow': ("...I know.", 'smug'),
    'finale_sing': ("¡Ay, ay, ay, ay! ¡Canta y no llores!", 'singing'),
    'finale_concert': ("I have a CONCERT, you little—!", 'furious'),
    'finale_showoff': ("...Show off.", 'contempt'),
    'finale_ectoplasm': ("Running a little low on ectoplasm...", 'nervous'),
    'finale_comeon': ("Come on, come on, come on...", 'pleading'),
    'finale_ride': ("...I should have asked El Gigante for a ride.", 'deflated'),
    'finale_gigante': ("...Gigante?", 'uneasy'),
    'finale_joke': ("NO NO NO, it was a JOKE!", 'panic'),
    'finale_gracias': ("...Gracias, gordo.", 'dazed'),
    'finale_venue': ("Now THAT... is a venue.", 'awed'),
    # Act III, the line (docs/FINALE.md §7)
    'finale_looksgood': ("Hm. It looks good on them.", 'vain'),
    'finale_excuse': ("Excuse me. Pardon. Final boss, coming through.", 'showman'),
    'finale_scary': ("Yes, yes. Very scary.", 'dry'),
    'finale_nono': ("HEY! That's MY ticket! ...You don't even LIKE music!", 'robbed'),
    'finale_autograph': ("Yes, yes, I love you TOO! ...Autographs AFTER the show.", 'adored'),
    'finale_gentlemen': ("Gentlemen. Papon. The FINAL boss.", 'showman'),
    'finale_finalboss': ("I am the FINAL. BOSS. Without me, there IS no finale!", 'outraged'),
    'finale_whoami': ("Do you know who I AM?!", 'furious'),
    'finale_wait': ("Fine. I'll WAIT.", 'sulky'),
    'finale_perfecto': ("...Perfecto.", 'deflated'),
    'finale_told': ("Seeee? I TOLD you.", 'smug'),
    'finale_fit': ("HIM?! He doesn't even FIT!", 'incredulous'),
    'finale_closeit': ("Wait, wait. Close it. ...I'm making an ENTRANCE.", 'hushed'),
    # Act IV, the party (docs/FINALE.md §9: every line new, none of the fight's)
    'finale_love': ("Do you hear that? They MISSED me.", 'basking'),
    'finale_hola': ("Hola, muchachas...", 'suave'),
    'finale_onedance': ("I kept the world warm for ten thousand years... and I can't get ONE dance.", 'deflated'),
    'finale_whystart': ("Ten thousand years, amigo. Why start now?", 'fond'),
    'finale_notable': ("For the record... you were VERY notable.", 'grudging'),
    'finale_holddrink': ("Hold my drink.", 'scheming'),
    # the show (2026-12-21, the user: he "greets people and stuff", then he announces the band: "these were the 4 main players in the whole game")
    'finale_greet1': ("BUENAS NOCHES! ...Did you MISS me?!", 'overjoyed'),
    'finale_greet3': ("And YOU! ...I have no idea who you are. Thank you for coming!", 'greeting'),
    'finale_ann_one': ("You all came back from the dead tonight... for ONE reason.", 'teasing'),
    'finale_ann_not': ("...It's not ME?", 'cracking'),
    'finale_ann_night': ("...Well. It IS their night.", 'heartfelt'),
    'finale_ann_mex': ("On the drums! He lives in a CAVE! And he brought a weapon you are ALL too familiar with... MYSTERIOUS MEX!", 'relishing'),
    'finale_ann_zero': ("On the bass! He dug up half the Nether, and beat everyone who lived in it... ZERO BARBECUE!", 'ringmaster'),
    'finale_ann_blind': ("On lead guitar! He died FOUR HUNDRED times... and he NEVER stayed down! BLIND HUSTLER!", 'ringmaster'),
    'finale_ann_melvin': ("And on the microphone! He was too busy BUILDING to do anything notable... but he's got a NICE basement! MELVIN!", 'ringmaster'),
    'finale_ann_go': ("They beat every single one of you... and you came ANYWAY! Make some NOISE!", 'ringmaster'),
    'finale_backup': ("Every star needs a backup singer.", 'smug'),
    'finale_forme': ("...For me?", 'touched'),
    # the second Act IV (2026-12-21, docs/FINALE_ACT4.md §6)
    'finale_franklin': ("Father Franklin the Ninja, with Franklin's Giant Slaying Zircon... ...Franklin! Welcome!", 'greeting'),
    'finale_groids': ("Ladies and gentlemen... and other things with too many heads... THE GROIDS!", 'ringmaster'),
    'finale_amateur': ("Amateur.", 'smug'),
    'finale_start': ("You were here at the START?", 'touched'),
    # (2026-12-22, the user: the old players "come on stage too"; contractions everywhere)
    'finale_getup': ("Amigos! What are you waiting for? Get UP here!", 'greeting'),
    'finale_front': ("Then you are in the FRONT, amigos!", 'greeting'),
}

# (2026-12-22) Lines whose deliveries turn too far for one take ("Get UP here!" came out a question behind "What are you waiting for?"):
# each part taken by itself, picked, and joined (`joined`) with this many seconds between. {line: [(text, mood, gap after)]}
PARTS = {
    'finale_greet1': [("¡Buenas noches!", 'arena', 0.28), ("Did you miss me?!", 'missme', 0)],
    'finale_entrance': [("One moment, please!", 'stuckpolite', 0.25), ("I'm... making...", 'heave', 0.12), ("an entrance!", 'burstout', 0)],
    'finale_told': [("See?", 'gloatsee', 0.22), ("I told you.", 'gloattold', 0)],
    'finale_finalboss': [("I am the final. Boss.", 'thunder', 0.3), ("Without me, there is no finale!", 'cracking_up', 0)],
    'finale_getup': [("Amigos! What are you waiting for?", 'greeting', 0.10), ("Get up here!", 'order', 0)],
    'finale_ann_melvin': [("And on the microphone!", 'ringmaster', 0.30),
                          ("He was too busy building to do anything notable... but he's got a nice basement!", 'confiding', 0.35), ("Melvin!", 'name', 0)],
}
LIFT = {'soul_call.0': -1.5, 'soul_call.1': -1.5, 'soul_call.3': -2.0, 'soul_ask.0': -4.0, 'soul_ask.1': -0.5, 'soul_ask.2': 1.0, 'soul_ask.3': 2.5, 'finale_told.0': -1.0,
        'finale_entrance.0': -2.0, 'finale_entrance.2': 2.5, 'finale_greet1.0': 1.0, 'finale_getup.1': 1.5, 'finale_ann_melvin.1': -2.0, 'finale_ann_melvin.2': 2.0}          # dB over the rest of its line
PARTS['tale_ofcourse'] = [("Of course he did.", 'ofcourse', 0.34), ("He can't keep MY NAME out of his mouth.", 'myname', 0)]
PARTS['tale_coupon'] = [("I knew it was real, the moment I saw it. I had to see...", 'testing', 0.9), ("if YOU were.", 'testing', 0)]
ONCE = 88          # the tick of the line "Not one time." starts on
PARTS['tale_throne'] = [("You see that throne up there?", 'upthere', 0.55), ("I never sat on it.", 'neversat', 1.15), ("Not one time.", 'notonce', 0)]
PARTS['soul_call'] = [("My brothers...", 'callone', 0.5), ("My brothers... my sisters.", 'sisters', 1.0), ("This is the last fight of our people.", 'lastfight', 0.95), ("And I cannot win it alone.", 'notalone', 0)]
PARTS['soul_ask'] = [("Tonight, I ask you for everything.", 'everything', 0.75), ("Give me your hearts!", 'hearts', 0.35), ("Give me your SOULS!", 'souls', 0.55), ("GRANT ME YOUR STRENGTH!", 'strength', 0)]
PARTS['p4_meet'] = [("Come DOWN and meet the one who wants MY throne!", 'mythrone', 0)]      # (these three: tools/call_names.py)
PARTS['p4_talking'] = [("NOW we're TALKING!!", 'blaze', 0)]
PARTS['p4_quetzal'] = [("¡Quetzalcóatl!", 'summon', 0)]
PARTS['p4_kukul'] = [("¡Kukulcán!", 'summon', 0)]
PARTS['p4_honor'] = [("Señores...", 'senores', 0.45), ("it has been an honor, every single night.", 'anhonor', 0.7), ("But I need you to play one last SONG for me.", 'lastsong', 0)]
PARTS['p4_muchachas'] = [("HEY!! Where are my MUCHACHAS?!", 'wheregirls', 0)]
PARTS['p4_dance'] = [("This was NEVER a fight, amigo.", 'neverfight', 0.3), ("It is... a DANCE!", 'adance', 0.4), ("Keep up with me...", 'keepup', 0.15), ("or FALL.", 'orfall', 0)]
PARTS['p4_goodtime'] = [("COME ON!!!", 'comeon', 1.3), ("SHOW ME... A GOOD TIME!!!", 'goodtime', 0)]
# (his death, 2026-12-25)
PARTS['death_notyet'] = [("No...", 'spent', 0.75), ("Not yet...", 'spent', 0.95), ("I can still...", 'spent', 0)]
PARTS['death_itsyou'] = [("So... it really is true.", 'itistrue', 1.5), ("It's YOU.", 'recognise', 0)]
PARTS['death_warrior'] = [("The warrior...", 'thewarrior', 0.75), ("from the prophecy.", 'thewarrior', 0)]
PARTS['death_guardian'] = [("But the world... can't be without a guardian.", 'cantbe', 0.95), ("Not even for a...", 'evenfor', 0)]
PARTS['death_begun'] = [("No...", 'lowno', 0.45), ("It has already started.", 'itbegan', 0)]
PARTS['death_hurry'] = [("HURRY!", 'hurryup', 0.22), ("The world is out of BALANCE!", 'balance', 0)]
PARTS['death_take'] = [("The throne!", 'begthrone', 0.38), ("Take the THRONE!", 'begthrone', 0)]
PARTS['death_suits'] = [("Hahaha...", 'chuckle', 1.5), ("It suits you.", 'suitsyou', 0)]
PART = {'%s.%d' % (l, i): (text, mood) for l, parts in PARTS.items() for i, (text, mood, _) in enumerate(parts)}
# spoken in Spanish: the model's language and what Whisper hears it in (an English ear listens too: `ear`)
SPANISH = {'finale_greet1.0', 'truck_chef'}
# the little one's lines, in the same voice from a smaller body: played this much faster (pitch and size of the mouth together)
SMALL = {'truck_chef': 1.42}
# other spellings of a line, given takes beside its own
ALSO = {'p4_honor.1': ["It has been an honor... every single night.", "It has been an HONOR, every... single... night."], 'p4_dance.0': ["This was never a fight... amigo.", "This was NEVER a fight, amigo!"],
        'p4_dance.2': ["Keep up with me!", "Keep UP with me..."], 'p4_talking.0': ["Now... we're... TALKING!!", "NOW we're TAAALKING!!"], 'p4_goodtime.0': ["COME OOON!!!", "Come ON!!!"], 'p4_goodtime.1': ["Show me a GOOD TIME!!!", "SHOW ME A GOOOD TIIIME!!!"],
        'p4_quetzal.0': ["Ketsalkóatl!!", "Quetzalcóóóatl!!"], 'p4_kukul.0': ["Kukulkán!!", "Kukulkáááán!!"], 'p4_meet.0': ["Come DOWN!! and meet the one who wants... MY THRONE!!"], 'p4_dance.1': ["It is a DANCE!"], 'p4_dance.3': ["or... FALL."],
        'p4_muchachas.0': ["HEEEY! Where are my muchaaachas?!"], 'p4_honor.0': ["Señores."], 'p4_honor.2': ["But I need you to play one last song... for me."],
        'tale_howgot': ["Do you wanna know how I got this scar?"], 'tale_askme': ["Did he say anything... about ME?", "Did he say anything about MEEE?"], 'tale_ofcourse.0': ["Of COURSE he did!"],
        'tale_ofcourse.1': ["He can't keep my name... out of his MOUTH."], 'tale_throne.1': ["I never... sat on it."], 'tale_throne.2': ["Not... one... time.", "Not one time..."],
        'soul_call.0': ["My brotherrrs..."], 'soul_call.1': ["My brothers. My sisters."], 'soul_baked': ["You know, it's not right to go into a fight... HALF BAKED."], 'soul_ask.1': ["Give me your HEARTS!"], 'soul_ask.2': ["Give me your SOOOULS!"], 'soul_ask.3': ["Grant me... your STRENGTH!!", "GRANT ME YOUR STREEENGTH!"], 'soul_final': ["The Final GAR-dee-un.", "The Final... Gardian.", "The Final Gardeeun."], 'soul_iam': ["I... am Papon."],
        'death_notyet.0': ["No.", "Hhh... no."], 'death_notyet.1': ["Not yet.", "Not... yet."], 'death_notyet.2': ["I can still", "I... can still..."], 'death_one': ["You know the one.", "You know... which one.", "You... know the one..."],
        'death_itsyou.0': ["So... it really... is true.", "So. It really is true."], 'death_itsyou.1': ["It's... YOU.", "It is you."], 'death_warrior.0': ["The warrior."], 'death_warrior.1': ["From the prophecy.", "Of the prophecy."],
        'death_guardian.0': ["But the world can't be without a guardian!", "But... the world... can't be without a guardian."], 'death_guardian.1': ["Not even for a"], 'death_begun.0': ["No.", "Hhh... no."], 'death_begun.1': ["It has already... started.", "It has... already started."], 'death_begun': ["No. It has already started.", "No... it has already... started."],
        'landed3': ["Encore? For you, amigo? Anything.", "An encore? For you, amigo... ANYTHING."], 'kite0': ["Where are you GOING?! The show... is HERE!", "Hey! Where are you GOING? The show is HERE!"], 'kill1': ["Rest in peace... and in salsa.", "Rest... in peace. And in SALSA."],
        'death_hurry.0': ["HURRYYY!!", "Hurry!"], 'death_hurry.1': ["The WORLD is out of BALANCE!!", "The world... is out of BAAALANCE!"], 'death_take.0': ["The THRONE!!", "The throoone!"], 'death_take.1': ["TAKE THE THRONE!!", "Take the THROOONE!!"],
        'death_suits.0': ["Heh heh heh...", "Hh... hh... hehe.", "Hmhmhm."], 'death_suits.1': ["It... suits you.", "It suits you..."], 'death_waited': ["All those centuries... I kept it warm for you."], 'death_fine': ["Don't cry. We will be fine."],
        'death_amigo': ["Amigo...", "My amigo."],
        'finale_told.0': ["Seeee?"], 'finale_told.1': ["I TOLD you."],
        'finale_entrance.2': ["an ENTRAAANCE!!"], 'finale_entrance.1': ["Nnngh! I'm... making..."], 'finale_getup.1': ["Get UP here.", "Get... UP... here!"], 'finale_ann_melvin.2': ["MELVIN!!", "Meeelvin!"]}
# (his kill lines: the same words without the capitals, which the clone now and then spells out or barks)
ALSO.update({k: [' '.join(w.capitalize() if w[:1].isupper() and (i == 0 or b[-1:] in '.!?') else w.lower() if w.isupper() and len(w) > 1 else w for i, (b, w) in enumerate(zip([''] + t.split(), t.split())))]
             for k, (t, _) in LINES.items() if k.startswith('kill_p')})
# (2026-12-22, the user: "it sounds like a question rather than a statement") statements: a take whose pitch climbs at its end never wins
# (`ending`: the built ones ended 7 to 12 semitones over the line's middle, because the pick likes a wide range)
FALLS = {'death_begun', 'death_begun.0', 'death_begun.1', 'landed3', 'kill1', 'death_notyet.0', 'death_notyet.1', 'death_notyet.2', 'death_one', 'death_amigo', 'death_itsyou.0', 'death_itsyou.1', 'death_warrior.0', 'death_warrior.1', 'death_guardian.0', 'death_suits.1', 'finale_greet1.0', 'finale_entrance.2', 'finale_closeit', 'finale_nono', 'finale_autograph', 'finale_told.1', 'finale_finalboss.0', 'finale_finalboss.1', 'finale_notable', 'finale_getup.0', 'finale_getup.1', 'finale_ann_melvin.0', 'finale_ann_melvin.1', 'finale_ann_melvin.2'}


def script(line):
    """(text, mood) of a line or of a part of one."""
    return LINES[line] if line in LINES else PART[line]


FRESH |= {k for k in LINES if k.startswith('p4_')}
FRESH |= {'landed3', 'kite0', 'kill1'} | {k for k in LINES if k.startswith('kill_p')}
FALLS |= {k for k in LINES if k.startswith('kill_p')}
FRESH |= {k for k in LINES if k.startswith(('finale_', 'truck_', 'tequila_', 'tale_', 'last_', 'death_', 'open_', 'soul_'))} | set(PART)

# (2026-12-17, the user: "some cut off") The clone stops generating inside the last syllable of most takes, and the zero padding
# after it fools clipped(). As in GroidCinematics tools/gen_voice.py: these lines are spoken with PAD after them and cut (cut_pad)
# in the first silence after Whisper's end of their own last word; a take with no such silence is marked clipped.
PAD = ' Hmm.'
PADDED = {k for k in LINES if k.startswith(('finale_', 'truck_', 'tequila_', 'tale_', 'last_', 'death_', 'open_', 'soul_'))} | {'qte_broken', 'weak', 'landed3', 'kite0', 'kill1'} | {k for k in LINES if k.startswith('kill_p')} | set(PART)
# how far each is acted up from its take (tools/voice_act.py): his own intonation pulled wider, higher, faster, shaking.
# (2026-12-17, the user: the finale's lines "ghostly", "pitched up too high and dont sound like him") Not on the finale any more:
# the vocoder's shifts were what made him sound processed; the feeling comes from the takes (more of them, both references).
ACT_OFF = {
    'finale_entrance': dict(range=1.5), 'finale_applause': dict(range=1.3, shift=0.5), 'finale_dead': dict(range=1.5, speed=0.96),
    'finale_fantastic': dict(range=1.6, shift=0.8), 'finale_candle': dict(range=1.35, shift=1.2, shake=0.25), 'finale_effect': dict(range=1.45),
    'finale_ticket': dict(range=1.35, shift=0.8), 'finale_without': dict(range=1.4, shift=1.6, speed=1.02),
    'finale_autographs': dict(range=1.25, shift=1.2), 'finale_fan': dict(range=1.35, shift=0.8, shake=0.3),
    'finale_time': dict(range=1.6, shift=0.8), 'finale_late': dict(range=1.25, shift=2.6, speed=1.05, shake=0.45),
    'finale_keys': dict(range=1.5, shift=2.2, speed=1.10, shake=0.3), 'finale_right': dict(range=1.5),
    'finale_generous': dict(range=1.45), 'finale_rental': dict(range=1.35, shift=-0.6, speed=0.96),
}
ACT = {}
# half of these lines' takes are cloned from the calm reference too, the other half from the worked-up one: the pick compares them
BOTH_REFS = set(PADDED)


def cut_pad(y, sr, words, n, floor=0.01):
    """A padded take cut after its line: in the first 150 ms of quiet (40 dB under the peak; a final stop's closure is shorter)
    after the end of its n-th word, with the pad's sound after it. None if it stopped in the line itself."""
    if not words or len(words) < n:
        return None
    end = words[n - 1][2]
    limit = words[n][1] + 0.05 if len(words) > n else len(y) / sr
    pk = float(np.abs(y).max()) + 1e-9
    frame = int(0.01 * sr)
    rms = np.sqrt(np.convolve(y * y, np.ones(frame) / frame, mode='same') + 1e-12)
    quiet, need, run = rms < pk * floor, int(0.15 * sr), 0
    for i in range(max(0, int((end - 0.05) * sr)), int(min(limit, len(y) / sr) * sr)):
        run = run + 1 if quiet[i] else 0
        if run >= need:
            start, rest = i - need + 1, y[i + 1:]
            if len(rest) < int(0.05 * sr) or float(np.abs(rest).max()) < pk * 0.05:
                return None
            out = y[:start + int(0.1 * sr)].copy()
            f = min(len(out), int(0.03 * sr))
            out[-f:] *= np.linspace(1, 0, f) ** 2
            return out
    return None

# what the voice model is given to say, where the written line reads two ways ("lives": he said it like "alive")
SPOKEN = {
    'soul_final': "The Final Gardian.",          # (2026-12-24, the user: "he says gawrdian like in a Spanish way")
    'qte_broken': "Ay! My back! My poor back!",          # (2026-12-26, the user: "OW" in capitals was spelled out, "O" "W")
    'truck_fraud': "FRAWD!!!",
    'truck_who': "Do you even KNOW who I AM?!!",
    'truck_manager': "AND the MANAGER!!!",
    'tequila_lives': "NOBODY! Cheats MY truck! And LIVES! To tell the TALE!!!",
    'truck_chef': "¿El chef?",
    'truck_well': "Well... Yes.",
    # (2026-12-17, the user: 'when he says "ME" he says "M" "E"') the finale's words in capitals read as letters: said in lower case
    'finale_fantastic': "...And I still look fantastic!",
    'finale_candle': "A candle? For me?! Oh... you shouldn't have!",
    'finale_without': "The finale?! ...Without me?!",
    'finale_autographs': "Wait! Come back! Autographs are free today!",
    'finale_fan': "You stayed! ...A true fan.",
    'finale_generous': "So generous of me... So stupid.",
    'finale_late': "Ay!! Dios mio!! I'm going to be late!!",       # in capitals "late" came out "latey"
    'finale_keys': "The keys! The KEYS! Where are the KEYS?!",
    'finale_rehearse2': "No, no. Ladies... and gentlemen...",
    'finale_rehearse3': "Laaaadies... aaaand... gentlemeeeen!",
    'finale_sorry': "Ay... Lo siento, amigo.",
    'finale_sing': "Ayyy, ay, ay, ayyyy! Cantaaa, y no llores!",
    'finale_showoff': "Hmph! Show off!",
    'finale_concert': "I have a concert, you little...!",
    'finale_joke': "No, no, no! It was a joke!",
    'finale_venue': "Now that... is a venue.",
    'finale_wait': "Fine! I'll wait.",
    'finale_onedance': "I kept the world warm for ten thousand years... and I can't get one dance.",
    'finale_fit': "Him?! He doesn't even fit!",
    'finale_ann_not': "...It's not... me?!",
    'finale_ann_night': "...Well. It is their night.",
    'finale_ann_mex': "On the drums! He lives in a cave! And he brought a weapon you are all too familiar with... Mysterious Mex!",
    'finale_ann_zero': "On the bass! He dug up half the Nether, and beat everyone who lived in it... Zero Barbecue!",
    'finale_ann_blind': "On lead guitar! He died four hundred times... and he never stayed down! Blind Hustler!",
    'finale_ann_melvin': "And on the microphone! He was too busy building to do anything notable... but he's got a nice basement! Melvin!",
    'finale_ann_go': "They beat every single one of you... and you came anyway! Make some noise!",
    'finale_getup': "Amigos! What are you waiting for? Get up here!",
    'intro': "Nobody sees my bald head and livs to tell!",
    'upgrade': "It's about time I gave this thing an upgrade.",     # in capitals it came out "upi-grad"
    # the serpents' names as they sound (the bubble keeps the Nahuatl and Maya spellings)
    # (2026-10-05) "this scar" came out "this car" in every take (the two s sounds run together): a breath between them
    'vendor_fraud': "A FAKE coupon?! FRAWD!!! NOBODY steals MY tacos!",
    'lowhp0': "Ay, you look TIIRED, amigo.",
    'p4_bow': "Ketsalcoatl! Kookoolkahn! Come down, and meet the one who wants my throne!",
    'p4_serpientes': "Ketsalcoatl, Kookoolkahn... feast!",
    'p4_aliento': "Ketsalcoatl, Kookoolkahn... let them taste the fire of the old gods!",
    'p4_stage2': "Enough! Gigante, Ketsalcoatl, Kookoolkahn... all of you, with me! No more holding back!",
}
# phase four from one reference and a touch cooler, so every line of his is the same man (the screams drifted off his voice)
P4_GEN = {'temperature': 0.9}
# a take further than this below the line's best speaker match is not him (the drift the user heard)
SIM_GATE = 0.010

NO_CHECK = {'charm5', 'vendor_exposed', 'groan1', 'groan2', 'ascend'}          # Whisper cannot judge a scream or a lone word


def norm(s):
    s = s.lower().replace("'", '')
    return re.sub(r'[^a-z ]+', ' ', s).split()


def fold(s):
    import unicodedata
    return ''.join(c for c in unicodedata.normalize('NFD', s) if not unicodedata.combining(c))


def wer(ref, hyp):
    # (a held vowel, "nocheees", is the same word as "noches")
    r, h = ([re.sub(r'(.)\1+', r'\1', w) for w in norm(x)] for x in (ref, hyp))
    d = list(range(len(h) + 1))
    for i in range(1, len(r) + 1):
        prev, d[0] = d[0], i
        for j in range(1, len(h) + 1):
            cur = min(d[j] + 1, d[j - 1] + 1, prev + (r[i - 1] != h[j - 1]))
            prev, d[j] = d[j], cur
    return d[len(h)] / max(1, len(r))


def take_path(line, k):
    return os.path.join(CACHE, 'takes', '%s_%s.wav' % (line, k))


def meta_path():
    return os.path.join(CACHE, 'takes.json')


def signature(line):
    """What a line's takes were made from: if any of it changes, the line is taken again."""
    text, mood = script(line)
    if line in CLEAR:
        ref, direction = DIRECTION[mood]
        if line.startswith('p4_'):
            ref = 'animated'
        return {'text': SPOKEN.get(line, text), 'ref': ref, 'instruct': direction + CLARITY, 'gen': CLEAR_GEN}
    if line not in FRESH:
        ref, direction = OLD_DIRECTION[mood]
        return {'text': SPOKEN.get(line, text), 'ref': ref, 'instruct': direction}
    ref, direction = DIRECTION[mood]
    if line.startswith('p4_'):
        return {'text': SPOKEN.get(line, text), 'ref': 'animated', 'instruct': direction, 'gen': P4_GEN}
    if line in PADDED:
        sig = {'text': SPOKEN.get(line, text) + PAD, 'ref': ref, 'instruct': direction, 'gen': GEN}
        return dict(sig, language='Spanish', stt='es', ear='en') if line in SPANISH else sig
    return {'text': SPOKEN.get(line, text), 'ref': ref, 'instruct': direction, 'gen': GEN}


def have_ffmpeg():
    import shutil
    return shutil.which('ffmpeg') is not None


def wav_bytes(y, sr):
    import io
    buf = io.BytesIO()
    soundfile.write(buf, y, sr, format='WAV', subtype='PCM_16')
    return buf.getvalue()


def references():
    """{name: [wav bytes, transcript]}: cut from the reference recording, or (without it) his built lines strung
    together with a breath between them."""
    if os.path.exists(REFERENCE):
        return {name: [cut_reference(span), text] for name, (span, text) in REFS.items()}
    print('no %s: cloning from his own built lines (%s)' % (REFERENCE, REFS_FROM_LINES))
    out = {}
    for name, lines in REFS_FROM_LINES.items():
        parts, text = [], []
        for line in lines:
            y, sr = load_mono(os.path.join(ASSETS, 'sounds/voice/boss2/%s.ogg' % line))
            parts += [y, np.zeros(int(0.35 * sr), np.float32)]
            text.append(LINES[line][0].replace('...', ',').replace('!!!', '!'))
        out[name] = [wav_bytes(np.concatenate(parts[:-1]), sr), ' '.join(text)]
    return out


def cut_reference(span):
    return subprocess.run(['ffmpeg', '-loglevel', 'error', '-ss', str(span[0]), '-to', str(span[1]), '-i', REFERENCE,
                           '-ac', '1', '-ar', '24000', '-f', 'wav', 'pipe:1'], capture_output=True, check=True).stdout


# (2026-12-22) his two references are a man talking; a line to be roared is cloned from his own loudest built ones instead (batch_of's
# `loud`): the clone copies the delivery it is given
LOUD = ('finale_ann_go', 'finale_rehearse3')


def loud_reference():
    parts = []
    for line in LOUD:
        y, sr = load_mono(os.path.join(ASSETS, 'sounds/voice/boss2/%s.ogg' % line))
        parts += [trim(y, sr, -36), np.zeros(int(0.35 * sr), np.float32)]
    return [wav_bytes(np.concatenate(parts), sr), ' '.join(SPOKEN.get(line, LINES[line][0]) for line in LOUD)]


def batch_of(lines, more=False, loud=()):
    """What voice_modal.clone is asked for these lines: (the takes known so far, how many of each line are kept, the batch). `loud`: these
    from loud_reference() ('loud'), with other seeds than theirs."""
    meta = json.load(open(meta_path(), encoding='utf-8')) if os.path.exists(meta_path()) else {}
    have = {k: len(meta[k]['takes']) if more and k in meta else 0 for k in lines}
    batch = [dict(id=k, seed0=have[k], **signature(k)) for k in lines]
    for k in lines:
        if k in BOTH_REFS:
            sig = signature(k)
            batch.append(dict(id=k + '@', seed0=have[k], **dict(sig, ref='excited' if sig['ref'] == 'animated' else 'animated')))
            for i, text in enumerate(ALSO.get(k, ())):
                batch += [dict(b, id='%s@%d' % (b['id'], i), text=text + PAD) for b in batch if b['id'] in (k, k + '@')]
    batch = [b for b in batch if '@@' not in b['id'] or b['id'].split('@')[0] not in loud]          # (one reference: the same takes twice)
    for b in batch:
        if b['id'].split('@')[0] in loud:
            b.update(ref='loud', seed0=b['seed0'] + (20 if '@' in b['id'] else 0))
    return meta, have, batch


def generate(lines, more=False):
    """Takes for `lines` on the GPU; saved under tools/.cache/voice/takes with what Whisper heard. With
    `more`, TAKES more takes are added to the ones a line already has (new seeds)."""
    if MODAL_PROFILE:
        os.environ['MODAL_PROFILE'] = MODAL_PROFILE
    sys.path.insert(0, os.path.join(ROOT, 'tools'))
    import modal
    import voice_modal
    refs = references()
    meta, have, batch = batch_of(lines, more)
    print('cloning %d lines x %d takes on Modal (%s)...' % (len(batch), TAKES, MODAL_PROFILE or 'active profile'))
    os.makedirs(os.path.join(CACHE, 'takes'), exist_ok=True)
    with modal.enable_output(), voice_modal.app.run():
        # a few containers at once
        n = min(10, len(batch))
        chunks = [batch[i::n] for i in range(n)]
        done = {}
        for result in voice_modal.clone.map([refs] * n, chunks, [TAKES] * n):
            done.update(result)
    return keep(done, meta, have)


def keep(done, meta, have):
    """The takes voice_modal.clone returned, written to the cache (a padded line cut at its pad) and into `meta`."""
    for line in [k for k in done if '@' in k]:
        done[line.split('@')[0]] = done[line.split('@')[0]] + done.pop(line)
    for line, takes in done.items():
        if not have[line]:
            for old in glob.glob(take_path(line, '*')):
                os.remove(old)
            meta[line] = dict(signature(line), takes=[])
        for k, t in enumerate(takes, start=have[line]):
            uncut = False
            if line in PADDED:
                import io
                y, sr = soundfile.read(io.BytesIO(t['wav']), dtype='float32')
                said = [w for w in t.get('words', []) if norm(w[0])]
                # its own last word as Whisper heard it ("I'm" for "I am" moves the count), else by the count
                n_w, last = len(norm(fold(SPOKEN.get(line, script(line)[0])))), norm(script(line)[0])[-1]
                n_w = max([i + 1 for i, w in enumerate(said) if norm(w[0])[0].startswith(last[:4])] or [n_w])
                # (2026-12-22) his reference has some noise under it, and so do some takes: quiet may be 30 dB under the peak, if not 40
                cut = cut_pad(y, sr, said, n_w)
                cut = cut if cut is not None else cut_pad(y, sr, said, n_w, 0.03)
                uncut = cut is None
                t['wav'] = wav_bytes(y if uncut else cut, sr)
                if len(norm(t['heard'])) > n_w:
                    t['heard'] = ' '.join(t['heard'].split()[:n_w])
            with open(take_path(line, k), 'wb') as f:
                f.write(t['wav'])
            meta[line]['takes'].append({'heard': t['heard'], 'seconds': t['seconds'], 'sim': t.get('sim'), 'conf': t.get('conf'),
                                        'minconf': t.get('minconf'), 'uncut': uncut, 'words': t.get('words'), **({'ear': t['ear']} if 'ear' in t else {})})
        json.dump(meta, open(meta_path(), 'w'), indent=1)
    return meta


def load_mono(path):
    data, sr = soundfile.read(path, dtype='float32', always_2d=True)
    y, end = data.mean(axis=1), HMM.get(os.path.basename(path)[:-4])
    if end:
        y, f = y[:int(end * sr)].copy(), int(.04 * sr)
        y[-f:] *= np.linspace(1, 0, f)
    return y, sr


# takes picked with the pad's "Hmm" still on them (cut_pad found no quiet): where it is quiet, in seconds
HMM = {'death_warm_16': 2.5, 'p5_song_3': 1.74, 'p5_cant.1_10': 2.72, 'p5_cant.2_12': 2.1, 'p5_men.2_15': 1.46, 'p5_men.3_3': .84}


def clipped(y, sr):
    """Whether the model stopped mid-sound (the take ends on a word, not on silence)."""
    peak = np.abs(y).max() + 1e-9
    return np.sqrt(np.mean(y[-int(0.05 * sr):] ** 2)) / peak > 0.03


def expressiveness(y, sr):
    """How much the take moves: its pitch range (semitones between the 10th and 90th percentile, on a
    median-smoothed track with octave slips thrown out), loudness swing (dB), the pauses (0.18 s or more)
    inside it, and how bright the voice is (spectral centroid, Hz: a shout is brighter)."""
    import librosa
    import scipy.signal
    y = librosa.resample(y, orig_sr=sr, target_sr=16000)
    hop = 160
    f0, voiced, _ = librosa.pyin(y, fmin=60, fmax=500, sr=16000, frame_length=1024, hop_length=hop)
    rng, bright, med = 0.0, 0.0, 0.0
    if np.count_nonzero(voiced) > 8:
        st = 12 * np.log2(np.where(voiced, f0, np.nan))
        med = float(np.nanmedian(st))
        st = np.where(np.abs(st - med) > 10, np.nan, st)
        good = st[~np.isnan(st)]
        if len(good) > 8:
            good = scipy.signal.medfilt(good, 5)
            rng = float(np.percentile(good, 90) - np.percentile(good, 10))
        cent = librosa.feature.spectral_centroid(y=y, sr=16000, n_fft=1024, hop_length=hop)[0][:len(voiced)]
        bright = float(np.mean(cent[voiced[:len(cent)]]))
    db = 20 * np.log10(librosa.feature.rms(y=y, frame_length=400, hop_length=hop)[0] + 1e-6)
    speech = db > np.percentile(db, 95) - 25
    dyn = float(np.percentile(db, 95) - np.percentile(db[speech], 20)) if speech.any() else 0.0
    idx = np.nonzero(speech)[0]
    pauses, run = 0, 0
    for x in (~speech[idx[0]:idx[-1]] if len(idx) else []):
        run = run + 1 if x else 0
        if run == int(0.18 * 16000 / hop):
            pauses += 1
    return {'range': rng, 'dyn': dyn, 'pauses': pauses, 'bright': bright, 'f0': med}


def ending(y, sr, span=0.5):
    """How the pitch moves over the last `span` seconds of the voice: {'slope': semitones a second, 'end': where it stops against the line's
    median, 'fall': how far under the highest of that half second it stops}; None when it has no pitch to measure."""
    import librosa
    y = librosa.resample(trim(y, sr, -36), orig_sr=sr, target_sr=16000)
    f0, voiced, _ = librosa.pyin(y, fmin=60, fmax=500, sr=16000, frame_length=1024, hop_length=160)
    at = np.where(voiced)[0]
    if len(at) < 10:
        return None
    st = 12 * np.log2(np.where(voiced, f0, np.nan))
    last = st[max(0, at[-1] - int(span * 100)):at[-1] + 1]
    t = np.where(~np.isnan(last))[0]
    end = float(np.median(last[t][-6:]))
    return {'slope': float(np.polyfit(t / 100, last[t], 1)[0]), 'end': end - float(np.nanmedian(st)), 'fall': float(last[t].max()) - end}


def rises(e):
    """A question's ending: climbing, or left hanging at its height."""
    return e is None or e['slope'] > 0 or e['fall'] < 2 or e['end'] > 1


def heard_energy(heard):
    """What Whisper's transcript gives away about the delivery: exclamation marks, words in capitals, a
    stretched vowel (a yell)."""
    caps = sum(1 for w in re.findall(r"[A-Za-z']+", heard) if len(w) > 1 and w.isupper())
    stretch = max((len(m.group(0)) for m in re.finditer(r'([a-zA-Z])\1{2,}', heard)), default=0)
    return heard.count('!'), caps, stretch


# takes chosen by ear over the automatic pick: line -> take index
PICKED = {
    # (2026-12-27, by the picture of each: spectrograms and pitch) both halves out of one take (BORROWED, tools/line_ways.py): "No" torn up from 110 to 360 Hz, cracking, and all the way down again; "already" 265,
    # a catch, "started" 410 breaking down to 280 (a low, quiet one before it, 130 to 100 Hz, was "no emotion and very flat")
    # "Encore?" up, "amigo" let go, a second of nothing, "ANYTHING" 230 down to 110; "GOING" and "HERE" both at 290, the show straight after; "peace" let down, "AND" up at 305 and "salsa" down from it
    'death_begun.0': 0, 'death_begun.1': 0, 'landed3': 14, 'kite0': 29, 'kill1': 38,
    'weak': 9,                                  # (the only one with a real pause: "Feeling... weak?")
    # (2026-12-25, his death again, by the curve of the voice: down at the end of each, and the frantic ones high and moving; the chuckle by an ear for them: tools/voice_tags.py)
    # (the fifth version: the user: "tamer ... every end of the line has his voice pitched up", "find a good NO", "it needs to be sincere"; each of these goes down at its end)
    'death_notyet.0': 9, 'death_notyet.1': 65, 'death_notyet.2': 54, 'death_itsyou.0': 0, 'death_one': 22, 'death_amigo': 3,
    'death_itsyou.1': 41, 'death_warrior.0': 6, 'death_warrior.1': 32, 'death_guardian.0': 24, 'death_guardian.1': 22,
    'death_hurry.0': 28, 'death_hurry.1': 34, 'death_take.0': 53, 'death_take.1': 6, 'death_suits.0': 65, 'death_suits.1': 32,
          'death_warm': 16, 'death_fine': 20,          # (2026-12-25: the slow ones, falling at the end)
          # (2026-12-24, scene 6 after the smirk) at his own pitch, said right, the clearest of them
          # (and again, shouted: the user, "monotone and no emotion") by their tune: NOW at 311 Hz, "TALKING" 345 falling to 108; ON 369 to 201; "a good TIME" from 190 up to 369 and held;
          # the first name 295 up to 333, two seconds and a half of it; the second 361 down to 282; low and sly, and up to 306 on "MY THRONE"
          'p4_talking.0': 44, 'p4_goodtime.0': 63, 'p4_goodtime.1': 60, 'p4_quetzal.0': 0, 'p4_kukul.0': 0, 'p4_meet.0': 0,          # (tools/call_names.py)
          'p4_muchachas.0': 33, 'p4_honor.0': 32, 'p4_honor.1': 82, 'p4_honor.2': 36, 'p4_dance.0': 90, 'p4_dance.1': 75, 'p4_dance.2': 91, 'p4_dance.3': 86,
          # (2026-12-24, scene 5) by word: "this scar" in one breath on one s, a fifth under the line; "me" swoops 150 to 300 Hz and hangs there; "did" lands at 100 Hz; "MY NAME" the
          # longest, swelling, "out of his mouth" thrown away; "real" the top of its line; "see" held level for half a second; "YOU" 150 to 260 Hz and the longest, "were" down to 95
          'tale_howgot': 17, 'tale_askme': 65, 'tale_ofcourse.0': 24, 'tale_ofcourse.1': 5, 'tale_coupon.0': 0, 'tale_coupon.1': 0,
          # the throne: asked low and easy (135 to 200 Hz); a plain fact, down to 78 Hz; three words with air between them, all the way down to 67
          'tale_throne.0': 4, 'tale_throne.1': 9, 'tale_throne.2': 50,
          # (2026-12-24) by pitch and push: climbs to the top of his voice on "I AM" (259 to 317 Hz); loud to the last word (342 to 370 Hz)
          'truck_who': 8, 'truck_manager': 10,
          # LIVES the loudest word and TALE the longest, the pitch falling on it (424 to 317 Hz): it ends, it is not cut off
          'tequila_lives': 9,
          # (2026-12-23) by pitch: all in his own chest voice (110 to 230 Hz, none of it squeaked); "buenas noches" said quick, "ches" with its open e (474 / 1815 Hz)
          'finale_nono': 9, 'finale_closeit': 0, 'finale_autograph': 9, 'finale_greet1.0': 18,
          'finale_told.0': 38, 'finale_told.1': 24,
          # (2026-12-22) his voice cracks up on "me"; level and voiced, falling on "night" (others are
          # breathed, or turn it into a question); lowest on "all too familiar with", highest on the name
          # (2026-12-22) shouted, "ches" said long with an open e (first two formants 510 / 1890 Hz; the "cheese" had 350 / 2250), falling; the
          # order in one breath, falling; "VERY" the loudest, longest and highest word, falling; the name loud and falling
          'finale_getup.1': 17, 'finale_notable': 27, 'finale_ann_melvin.1': 1, 'finale_ann_melvin.2': 19,
          'finale_ann_not': 3, 'finale_ann_night': 4, 'finale_ann_mex': 7,
          # (2026-12-24) by pitch, by effort and by how they end: hoarse and falling away for the first four; 293, 440, 500 Hz for the three he cries out
          'soul_call.0': 16, 'soul_call.1': 8, 'soul_call.2': 21, 'soul_call.3': 2, 'soul_ask.0': 12, 'soul_ask.1': 41, 'soul_ask.2': 41, 'soul_ask.3': 41,
          'soul_baked': 19, 'soul_iam': 24, 'soul_final': 64}
# (line, take): where it is cut before its pad, seconds, when Whisper's word times are too far off for cut_pad to find the quiet
# (part, take): the take of another line it is cut out of
# (the coupon, 2026-12-27: "knew" up to 200 Hz, "real" 230, let down over "see"; "YOU" 205 and all the way down to 85 on "were")
# the pad's "Hmm" left on a part in the middle of a line that is locked with its timing: seconds of the BUILT line that are silence (2026-12-27; found with every take that is `uncut`)
HUSHED = {'truck_who': (1.50, 9), 'tale_ofcourse': (1.18, 1.92)}
BORROWED = {('tale_coupon.0', 0): ('tale_coupon_testing', 10), ('tale_coupon.1', 0): ('tale_coupon_testing', 10), ('death_begun.0', 0): ('death_begun_horror', 68), ('death_begun.1', 0): ('death_begun_horror', 68)}
CUT = {('tale_coupon.0', 0): 3.40, ('tale_coupon.1', 0): 0.93, ('death_begun.0', 0): 1.10, ('finale_ann_melvin.2', 19): 0.97, ('weak', 9): 3.1}
# (line, take): seconds into it where what is kept starts ("my sisters" on its own came out in somebody else's voice: said in one breath with "my brothers", and that taken off)
FROM = {('tale_coupon.1', 0): 3.40, ('death_begun.1', 0): 1.10, ('soul_call.1', 8): 1.88, ('weak', 9): 0.52}
# (line, take): dB off everything over 4.5 kHz (two words that are half S)
SOFTER = {('soul_call.1', 8): 5}
# a breath held inside a line, once it is built (--hold): {line: (where, how long, its length with it)}, seconds. "I am Papon...", a second of nothing
PAUSED = {}
SYNTH = {'death_go'}             # (2026-10-06) not read out by the model at all: tools/gen_p4_roar.py synthesizes it; build() leaves it as built


def lives_ok(path):
    """intro: "...and LIVES to tell" said with the short i (the vowel before the v: first formant under about 600 Hz), not
    "lyves" (an open a gliding up: F1 about 750). The v found by Rhubarb (mouth shape G), the vowel the 0.2 s before it."""
    import librosa
    y, sr = load_mono(path)
    y = trim(y, sr)
    with tempfile.TemporaryDirectory() as tmp:
        w = os.path.join(tmp, 'a.wav')
        soundfile.write(w, y, sr, subtype='PCM_16')
        cues = rhubarb(w, LINES['intro'][0])
    gs = [c[0] for c in cues if c[1] == 'G']
    if not gs:
        return True
    gt = gs[-1]
    y = librosa.resample(y, orig_sr=sr, target_sr=10000)
    f1 = []
    for c in np.arange(gt - 0.2, gt - 0.02, 0.025):
        seg = y[int(c * 10000):int((c + 0.03) * 10000)]
        if len(seg) < 200:
            continue
        seg = seg * np.hamming(len(seg))
        seg = np.append(seg[0], seg[1:] - 0.63 * seg[:-1])
        r = np.roots(librosa.lpc(seg, order=12))
        f = sorted(x for x in np.angle(r[np.imag(r) >= 0.01]) * 10000 / (2 * np.pi) if 250 < x < 3500)
        if f:
            f1.append(f[0])
    return not f1 or float(np.median(f1)) < 600       # "A duel, amigo!" (Whisper heard the picked take as "A drill")


_PITCH = []


def his_pitch():
    """His own speaking pitch: the median (semitones, as expressiveness) over some of his built fight lines."""
    if not _PITCH:
        meds = []
        for line in ('intro', 'upgrade', 'p4_mistake', 'lowhp0', 'charm0'):
            path = os.path.join(ASSETS, 'sounds/voice/boss2/%s.ogg' % line)
            if os.path.exists(path):
                y, sr = load_mono(path)
                meds.append(expressiveness(y, sr)['f0'])
        _PITCH.append(float(np.median(meds)) if meds else 99.0)
    return _PITCH[0]


# (2026-12-18, the user: Act II's voices "still sound off") lines whose vowels are held: the big announcement, the sung one
HELD = {'finale_rehearse3', 'finale_sing'}


def pick_finale(line, info):
    """(2026-12-17, the user: the finale's lines "flat", the thank-you "pitched up too high and dont sound like him") Of the takes
    that say the line whole and are not cut off: the one whose voice moves most (pitch range, then loudness swing), never one pitched
    well over his own speaking voice, never one that sounds like someone else."""
    text, mood = script(line)
    said = SPOKEN.get(line, text)
    sims = [t.get('sim') for t in info['takes'] if t.get('sim')]
    gate = max(sims) - 0.03 if sims else -1
    tol = 6.0 if DIRECTION[mood][0] == 'excited' else 3.5
    cands = []
    for k, t in enumerate(info['takes']):
        path = take_path(line, k)
        if not os.path.exists(path):
            continue
        if 'f0' not in t.get('expr2', {}):
            y, sr = load_mono(path)
            t['expr2'] = expressiveness(trim(y, sr), sr)
            t['clipped'] = bool(t.get('uncut') or clipped(y, sr))
        if line in FALLS and 'ending' not in t:
            t['ending'] = ending(*load_mono(path))
        e = t['expr2']
        plain = lambda s: re.sub(r'([a-zA-Z])\1{2,}', r'\1', s)                       # ("Nooooo" is "No")
        err = wer(plain(said), plain(t['heard']))
        high = max(0.0, e['f0'] - (his_pitch() + tol))
        score = min(e['range'], 18) + 0.3 * min(e['dyn'], 24) - 4.0 * high + 1.0 * min(heard_energy(t['heard'])[0], 2) - 20 * err
        if line in HELD:                         # the held, stretched ones: the longer the better
            score += 4.0 * t.get('seconds', 0)
        # ("I'm" for "I am" is a fifth of a short line: allowed; a word wrong is paid for in the score)
        # (2026-12-18) a whisper (no voiced pitch at all: "...Show off." came out breathed) never wins
        cands.append(((t.get('sim') or 1) < gate, t['clipped'], err > 0.25, line in FALLS and rises(t['ending']), e['f0'] == 0, high > 4, -score, k))
    if not cands:
        return None, None
    best = min(cands)
    return best[-1], best[1:]


def pick(line, info):
    """The most expressive take that says the line (Whisper), sounds like him and is not cut off."""
    if line in PICKED and PICKED[line] < len(info['takes']):
        return PICKED[line], (0,)
    if line.startswith(('finale_', 'kill_p')) or line in PART:
        return pick_finale(line, info)
    text, mood = LINES[line]
    loud = '!' in text
    if line.startswith('p4_'):
        text = SPOKEN.get(line, text)                  # what Whisper should have heard (the names as they sound)
    sims = [t.get('sim') for t in info['takes'] if t.get('sim')]
    gate = (max(sims) - (0.03 if line in BOTH_REFS else SIM_GATE)) if sims and line in FRESH else -1
    cands = []
    for k, t in enumerate(info['takes']):
        path = take_path(line, k)
        if not os.path.exists(path):
            continue
        if 'expr2' not in t:
            y, sr = load_mono(path)
            t['expr2'] = expressiveness(y, sr)
            t['clipped'] = bool(t.get('uncut') or clipped(y, sr))
        e = t['expr2']
        excl, caps, stretch = heard_energy(t['heard'])
        err = wer(text, t['heard'])
        # (2026-10-04) the liveliest take that still sounds like him: pitch range counts most (a voice that moves), up to
        # where it turns shrill, then the swing in loudness; how close to his voice only breaks near-ties
        score = 1.6 * min(e['range'], 16) - 1.5 * max(0.0, e['range'] - 20) + 0.6 * min(e['dyn'], 24) \
            + 60 * ((t.get('sim') or 0.95) - 0.95)
        if line.startswith('finale_'):
            # (2026-12-17, the user: "flat", "pitched up too high and dont sound like him") livelier counts for more, and a take
            # pitched well over his own speaking voice (his built fight lines' median) is not him
            if 'f0' not in e:
                y, sr = load_mono(path)
                t['expr2'] = e = expressiveness(y, sr)
            score += 0.8 * min(e['range'], 18) + 0.3 * min(e['dyn'], 26)
            score -= 4.0 * max(0.0, e['f0'] - (his_pitch() + (6.0 if DIRECTION[mood][0] == 'excited' else 3.5)))
        if line not in FRESH:
            score = e['range'] + 0.4 * e['dyn'] + 40 * (t.get('sim') or 0)        # the pick they were built with
        # pauses: as many as the text has (its ellipses and full stops inside it), not more; and not word by word
        allowed = text.count('...') + len(re.findall(r'[.!?](?=\s+\S)', text.replace('...', '')))
        score -= 4.0 * max(0, e['pauses'] - allowed)
        words = max(1, len(norm(text)))
        score -= 12.0 * max(0.0, t['seconds'] / words - 0.55)
        if loud:
            score += 3.0 * min(excl, 3) + 2.0 * min(caps, 3)
        if mood in ('shout', 'angry', 'scream', 'outrage', 'triumph', 'threat'):
            score += e['bright'] / 250.0
        if mood == 'scream':
            score += 0.4 * min(e['dyn'], 30) + 2.0 * min(stretch, 5)
        if line == 'intro' and 'lives_ok' not in t:
            t['lives_ok'] = bool(lives_ok(path))
        if line == 'intro' and not t['lives_ok']:
            err = 1.0                                    # "lyves": as good as the wrong words
        if line in NO_CHECK:
            # the scream / a lone word: whatever Whisper made of it, a yell (a stretched vowel), short of words
            err = max(0, len(norm(t['heard'])) - 2) / 4
            score += 4 * min(stretch, 6) + t['seconds']
        # a line written to be shouted: a take Whisper heard as flat (no "!") only if no take was exclaimed
        flat = loud and excl == 0 and line not in NO_CHECK
        off = (t.get('sim') or 1) < gate                 # not his voice: only if every take is
        if line in CLEAR:
            # diction first: every word heard right, then how sure Whisper is of them (its least sure word counts too), then
            # the delivery
            conf = (t.get('conf') or 0) * 0.6 + (t.get('minconf') or 0) * 0.4
            cands.append((off, t['clipped'], round(min(err, 0.5) * 20) / 20, round(-conf * 25) / 25, flat, -score, k))
            continue
        cands.append((off, t['clipped'], round(min(err, 0.5) * 4) / 4, flat, -score, k))
    if not cands:
        return None, None
    # not cut off first, then said right (to a quarter of the words), then exclaimed if it should be, then the liveliest
    best = min(cands)
    return best[-1], best[1:]


def trim(y, sr, floor_db=-55, lead=0.05, tail=0.25):
    """Silence off both ends, with room left after the last sound, so no word's end is clipped; t = 0 is
    (just before) the first sound."""
    win = int(sr * 0.01)
    rms = np.sqrt(np.convolve(y * y, np.ones(win) / win, mode='same') + 1e-12)
    loud = np.where(20 * np.log10(rms / (np.abs(y).max() + 1e-9) + 1e-12) > floor_db)[0]
    if len(loud) == 0:
        return y
    a = max(0, loud[0] - int(lead * sr))
    b = min(len(y), loud[-1] + int(tail * sr))
    out = y[a:b].copy()
    out[:int(0.005 * sr)] *= np.linspace(0, 1, int(0.005 * sr))
    fade = min(int(0.08 * sr), max(1, len(out) - (loud[-1] - a)))      # only over the quiet tail
    out[-fade:] *= np.linspace(1, 0, fade)
    return out


def head(y, sr, floor_db=-24, lead=0.06):
    """Everything before the first word off (breath, hiss), its end left alone."""
    cut = len(y) - len(trim(y, sr, floor_db, lead, 9.0))
    out = y[cut:].copy()
    out[:int(0.01 * sr)] *= np.linspace(0, 1, int(0.01 * sr))
    return out


def loudness(y, sr, target=-9.5):
    if not have_ffmpeg():
        return loudness_py(y, sr)
    return loudness_ffmpeg(y, sr, target)


# what pyloudnorm measures on the lines mastered by loudness_ffmpeg (its meter reads them ~1.6 LU lower)
PY_TARGET = -11.1


def loudness_py(y, sr):
    """loudness_ffmpeg without ffmpeg (pip install pyloudnorm): one gain to the level the built lines measure at,
    then a soft limiter at 0.94."""
    import pyloudnorm
    lufs = pyloudnorm.Meter(sr).integrated_loudness(y)
    if not np.isfinite(lufs):
        return y
    out = y * 10 ** ((PY_TARGET - lufs) / 20)
    lim, knee = 0.94, 0.94 * 0.8
    a = np.abs(out)
    out = np.where(a > knee, np.sign(out) * (knee + (lim - knee) * np.tanh((a - knee) / (lim - knee))), out)
    return out.astype(np.float32)


def loudness_ffmpeg(y, sr, target=-9.5):
    """One gain for the whole line to an integrated loudness near `target` LUFS (ffmpeg ebur128), then a
    limiter, so he sits on top of the band and the crowd (they also duck under him: client/VoiceDuck)."""
    with tempfile.NamedTemporaryFile(suffix='.wav') as f:
        soundfile.write(f.name, y, sr, subtype='PCM_16')
        r = subprocess.run(['ffmpeg', '-hide_banner', '-nostats', '-i', f.name, '-af', 'ebur128', '-f', 'null', '-'],
                           capture_output=True, text=True).stderr
    m = re.findall(r'I:\s+(-?[\d.]+) LUFS', r)
    lufs = float(m[-1]) if m else -20.0
    with tempfile.TemporaryDirectory() as tmp:
        a, b = os.path.join(tmp, 'a.wav'), os.path.join(tmp, 'b.wav')
        soundfile.write(a, y, sr, subtype='FLOAT')
        subprocess.run(['ffmpeg', '-loglevel', 'error', '-y', '-i', a, '-af',
                        'volume=%.2fdB,alimiter=limit=0.94:attack=3:release=60:level=disabled' % (target - lufs), b], check=True)
        out, _ = soundfile.read(b, dtype='float32')
    return out[:len(y)] if len(out) >= len(y) else np.pad(out, (0, len(y) - len(out)))


FINALE_LUFS = -16.0


def finale_master(y, sr):
    """(2026-12-17, the user: the finale's lines "too loud and sudden... drowns out all the other sounds", "too dry and close",
    "bad audio quality") The finale's lines: down to FINALE_LUFS (the fight's are -9.5 to ride over a band and a crowd; here
    there are crickets), a soft fade in and out, a little open-air room (a ghost on a lot at night: short early reflections
    and a dark tail, 14% wet), and a soft limit far under full scale."""
    import pyloudnorm
    from scipy.signal import fftconvolve, lfilter
    y = np.asarray(y, dtype=np.float64)
    n = len(y)
    fade = int(0.012 * sr)
    y[:fade] *= np.linspace(0, 1, fade)
    y[-fade:] *= np.linspace(1, 0, fade)
    rng = np.random.default_rng(7)
    ir_len = int(0.9 * sr)
    t = np.arange(ir_len) / sr
    ir = rng.standard_normal(ir_len) * np.exp(-t / 0.22)
    ir = lfilter([0.18], [1, -0.82], ir)                                  # a dark tail (the night eats the highs)
    for d, g in ((0.011, 0.5), (0.019, 0.35), (0.031, 0.25), (0.047, 0.15)):   # the truck, the ground
        ir[int(d * sr)] += g * np.abs(ir).max()
    ir /= np.sqrt(np.sum(ir ** 2))
    wet = fftconvolve(y, ir)[:n + int(0.35 * sr)]
    dry = np.pad(y, (0, len(wet) - n))
    # (2026-12-17, the user: "get rid of the ghostly voice... his normal voice") dry: the room's tail read as a ghost's echo
    out = dry + 0.0 * wet
    tail = int(0.35 * sr)
    out[-tail:] *= np.linspace(1, 0, tail) ** 2
    lufs = pyloudnorm.Meter(sr).integrated_loudness(out)
    if np.isfinite(lufs):
        out *= 10 ** ((FINALE_LUFS - lufs) / 20)
    lim, knee = 0.7, 0.55
    a = np.abs(out)
    out = np.where(a > knee, np.sign(out) * (knee + (lim - knee) * np.tanh((a - knee) / (lim - knee))), out)
    return out.astype(np.float32)


def tracks(y, sr):
    """Loudness, pitch and accents at RATE Hz."""
    import librosa
    hop = sr // RATE
    rms = librosa.feature.rms(y=y, frame_length=hop * 2, hop_length=hop, center=True)[0]
    env = rms / (np.percentile(rms, 95) + 1e-9)
    env = np.clip(env, 0, 1) ** 0.8
    env = np.convolve(env, [0.25, 0.5, 0.25], mode='same')
    f0, voiced, _ = librosa.pyin(y, fmin=65, fmax=420, sr=sr, frame_length=hop * 8, hop_length=hop)
    n = len(env)
    f0, voiced = f0[:n], voiced[:n]
    semis = np.where(voiced, 12 * np.log2(np.nan_to_num(f0, nan=1.0) + 1e-9), np.nan)
    med = np.nanmedian(semis) if np.any(~np.isnan(semis)) else 0
    pitch = np.nan_to_num(semis - med, nan=0.0)
    pitch = np.clip(pitch, -8, 12)
    pitch = np.pad(pitch, (0, n - len(pitch)))
    # accents: where the loudness jumps (a syllable's onset), kept if it is a strong one
    rise = np.maximum(0, np.diff(env, prepend=0))
    rise = np.convolve(rise, [1, 1, 1], mode='same')
    acc = np.zeros(n)
    thr = max(0.12, np.percentile(rise, 90))
    last = -99
    for i in range(1, n - 1):
        if rise[i] >= thr and rise[i] >= rise[i - 1] and rise[i] >= rise[i + 1] and i - last > RATE * 0.22:
            acc[i] = min(1.0, rise[i] / (thr * 2))
            last = i
    # each accent decays over 0.25 s, so the client can read it as a pulse
    out = np.zeros(n)
    for i in np.nonzero(acc)[0]:
        for j in range(i, min(n, i + int(RATE * 0.25))):
            out[j] = max(out[j], acc[i] * (1 - (j - i) / (RATE * 0.25)))
    return env, pitch, out


def rhubarb_exe():
    """Rhubarb crashes (exit 139) when the path of its own folder is long, as in a worktree: it is run from a copy with a short one then."""
    if not RHUBARB:
        raise SystemExit('Rhubarb not found in tools/.cache/rhubarb (download Rhubarb-Lip-Sync-1.13.0-macOS.zip)')
    if os.name == 'nt' or len(RHUBARB[0]) < 170:
        return RHUBARB[0]
    import shutil
    short = os.path.join(tempfile.gettempdir(), 'papon_rhubarb')
    if not os.path.exists(os.path.join(short, os.path.basename(RHUBARB[0]))):
        shutil.copytree(os.path.dirname(RHUBARB[0]), short, dirs_exist_ok=True)
    return os.path.join(short, os.path.basename(RHUBARB[0]))


def rhubarb(wav_path, text):
    with tempfile.NamedTemporaryFile('w', suffix='.txt', delete=False) as d:
        d.write(re.sub(r'[^A-Za-z\' ,.!?]+', ' ', text))
    out = d.name[:-4] + '.json'
    try:
        # to a file: the Windows build prints nothing on stdout with -q
        subprocess.run([rhubarb_exe(), '-q', '-f', 'json', '-o', out, '-r', 'pocketSphinx', '--extendedShapes', 'GHX',
                        '--dialogFile', d.name, wav_path], capture_output=True, text=True, check=True)
        cues = json.load(open(out, encoding='utf-8'))['mouthCues']
    finally:
        os.unlink(d.name)
        if os.path.exists(out):
            os.unlink(out)
    return [[round(c['start'], 3), c['value']] for c in cues]


SHOWTIME = 70            # BossState.P2_SHOWTIME: the guitar close-up before he turns to you
# the song under scene 3: a segment and how many of its beats (boss/Song.OPENING is the same list: a check, fight/AuraCritic)
OPENING = (('intro', 80),)


def lengths(data):
    """What `beats` reads: every line's length; and when each part of a joined one starts, as 'line/i'."""
    out = {k: v['len'] for k, v in data['lines'].items()}
    for k, v in data['lines'].items():
        out.update({'%s/%d' % (k, i): at for i, at in enumerate(v.get('parts', []))})
    return out


def beats(lengths):
    """The phase-two cutscene's timing, in ticks from the start of each state, worked out from how long
    he takes to say things, so no line is cut off or talked over and every gesture lands on its words.
    PaponBossEntity, client/Cinematic, client/BossFace and gen_boss_anims all read these.
    `lengths`: line -> seconds."""
    import math
    L = lambda k: int(math.ceil(lengths.get(k, 2.0) * 20))
    # (2026-10-05) the band's lines are recorded too (gen_band_voice.py): room for them, not talked over (x1.1: a member
    # with a low voice plays his slower)
    band = {}
    band_path = os.path.join(ASSETS, 'voice/band.json')
    if os.path.exists(band_path):
        bj = json.load(open(band_path, encoding='utf-8'))
        band = {k: len(v) / bj['rate'] for k, v in bj['lines'].items()}
    BL = lambda k: int(math.ceil(band.get(k, 1.2) * 20 * 1.1))
    b = {}
    # the truck (BossState.TRUCK), one clock from the coupon to the leap; shots 1 to 15 of tools/fight_board.py
    b['truck.dig'] = 26                                                      # 1, the little one feels about in his pack
    b['truck.out'] = b['truck.dig'] + 22                                     # out it pops
    b['truck.offer'] = b['truck.out'] - 8                                    # from the counter: his face as he finds it
    b['truck.give'] = b['truck.out'] + 28                                    # both arms up: he sends it over, floating
    b['truck.pass'] = b['truck.give'] + 7                                    # 2, the two of them, the coupon between
    b['truck.take'] = b['truck.give'] + 38                                   # it stops in front of his face, upside down; a flick
    b['truck.over'] = b['truck.take'] + 18                                   # 3, over the little one
    b['truck.look'] = b['truck.over'] + 8
    b['truck.stop'] = b['truck.look'] + L('truck_look') + 12                 # 4, he reads; the griddle goes quiet; half the smile drops
    b['truck.half'] = b['truck.stop'] + 22
    b['truck.blank'] = b['truck.half'] + 18                                  # the other half
    b['truck.lean'] = b['truck.blank'] + 26                                  # 5, down to him, too sweet
    b['truck.where'] = b['truck.lean'] + 14
    b['truck.turn'] = b['truck.where'] + L('truck_where') + 8                # 6, the little one turns, points
    b['truck.point'] = b['truck.turn'] + 18
    b['truck.line'] = b['truck.point'] + 26                                  # 7, down the line at you
    b['truck.eyes'] = b['truck.line'] + 42                                   # 8, his eyes, too long
    b['truck.fraud'] = b['truck.eyes'] + 34                                  # 9, on the word
    b['truck.rip'] = b['truck.fraud'] + max(L('truck_fraud'), 24) + 4        # 10
    b['truck.counter'] = b['truck.rip'] + 30                                 # 11, up on the counter
    b['truck.who'] = b['truck.counter'] + 12
    b['truck.tilt'] = b['truck.who'] + L('truck_who') + 14                   # 12
    b['truck.chef'] = b['truck.tilt'] + 18
    b['truck.frozen'] = b['truck.chef'] + L('truck_chef') + 8                # 13, two full seconds
    b['truck.down'] = b['truck.frozen'] + 42                                 # 14
    b['truck.well'] = b['truck.down'] + 14
    b['truck.up'] = b['truck.well'] + L('truck_well') + 14                   # 15
    b['truck.manager'] = b['truck.up'] + 5
    b['truck.end'] = b['truck.manager'] + L('truck_manager') + 10            # 16, the leap
    # the tequila (BossState.CHUG), one clock from his landing to the roar (client/Cinematic.TEQUILA_CUTS)
    b['tequila.reach'] = 22                                                  # he has turned round to you; both hands behind his back
    b['tequila.out'] = b['tequila.reach'] + 12                               # two empty glasses, out of nowhere
    b['tequila.offer'] = b['tequila.out'] + 22                               # cut: the two of you; one is for you
    b['tequila.hold'] = b['tequila.offer'] + 12
    b['tequila.you'] = b['tequila.hold'] + 30                                # cut: you, over your glass: it is empty
    b['tequila.eyes'] = b['tequila.you'] + 34                                # cut: his eyes; the smile goes
    b['tequila.wide'] = b['tequila.eyes'] + 26                               # cut: arms flung open
    b['tequila.salud'] = b['tequila.wide'] + 13                              # clapped together, on the word
    b['tequila.cheers'] = b['tequila.salud'] - 3                               # (the recording breathes in first)
    b['tequila.bottle'] = b['tequila.salud'] + max(26, L('salud') + 4)       # cut: and out of the same nowhere, the bottle
    b['tequila.up'] = b['tequila.bottle'] + 24                               # at his lips
    b['tequila.through'] = b['tequila.up'] + 40                              # cut: down the bottle at his face
    b['tequila.drained'] = b['tequila.through'] + 46
    b['tequila.empty'] = b['tequila.drained'] + 4                            # cut: not a drop. One drop
    b['tequila.drip'] = b['tequila.empty'] + 22
    b['tequila.toss'] = b['tequila.drip'] + 18
    b['tequila.dizzy'] = b['tequila.toss'] + 14                              # cut: his eyes: three of you
    b['tequila.crash'] = b['tequila.dizzy'] + 12                             # the bottle lands, a long way off
    b['tequila.wrong'] = b['tequila.dizzy'] + 48                             # cut: over your shoulder: he has the wrong one
    b['tequila.lives'] = b['tequila.wrong'] + 10
    b['tequila.look'] = b['tequila.lives'] + L('tequila_lives') + 4          # you look at who he means; he finds you
    b['tequila.end'] = b['tequila.look'] + 26
    # the knockdown (2026-12-24, the user: "its also flat"; boss/SaltScene), one clock over P2_KNEEL, P2_TALK, P2_SEASON, P2_SCREAM: the blow, the knee, what is
    # coming out of him, his hand; "You made me BLEED, amigo", and he likes it; up; the apron at our feet; a snap of his fingers, and salt; GOLDEN; and it goes out of his face
    t = {'knee': 18, 'pov': 32, 'hand': 62, 'kneel_end': 92, 'bleed': 104}
    t['bled'] = t['bleed'] + 17
    t['wipe'] = t['bleed'] + L('bleed') + 2
    t['enough'] = t['wipe'] + 21
    t['up'] = t['enough'] + 8
    t['cold'] = t['enough'] + 22
    t['rip'] = t['enough'] + L('enough') + 4
    t['crack1'], t['crack2'] = t['rip'] + 27, t['rip'] + 35
    t['talk_end'] = t['rip'] + 46
    t['salt'] = t['talk_end'] + 6
    t['snap'] = t['salt'] + L('salt') - 1
    t['stop'] = t['snap'] + 13                   # it pulls up over his head
    t['pour'] = t['stop'] + 6
    t['bliss'] = t['pour'] + 26
    t['burst'] = t['pour'] + 56
    t['bake'] = t['burst'] + 10
    t['golden'] = t['bake'] + 8
    t['kiss'] = t['golden'] + max(20, L('golden') - 14)
    t['gone'] = t['kiss'] + 22
    t['season_end'] = t['gone'] + 15
    t['scream'] = t['season_end'] + 14
    t['wide'] = t['scream'] + 23
    t['mouth'] = t['wide'] + 18
    t['scream_end'] = t['mouth'] + 16
    b.update({'salt.' + k: int(v) for k, v in t.items()})
    b['season.kiss'] = t['kiss'] - t['talk_end']
    b['scream.end'] = t['scream_end'] - t['season_end']
    # his coliseum and his band asleep in it (the user: "a little flat and he talks too close to the mariachi"; boss/WakeScene), one clock from P2_ARRIVE to P2_COUNT:
    # down he comes; "WELCOME... to MY COLISEUM!!!"; "ARE YOU READY?!"; "MUSIC, MAESTRO!!!" and nothing. The band, asleep. "Maestro?" Over he goes; the spatula; "WAKE UP";
    # "One moment, amigo"; hats, horns, shades; a snore; "YOU TOO, GORDO!!!"; thirteen of them, ready; and the count
    t = {'sand': 34, 'land': 48, 'rise': 60, 'welcome': 74}          # (the first second and more is white: the stands have to be there when it clears)
    t['mine'] = t['welcome'] + 20
    t['roar1'] = t['welcome'] + L('welcome') + 1
    t['fans'] = t['roar1'] + 19
    t['ready'] = t['fans'] + 34                  # (the bowl's name is up over both: client/TitleCard)
    t['roar2'] = t['ready'] + L('listos') - 3
    t['spin'] = t['roar2'] + 22
    t['music'] = t['spin'] + 6
    t['snap'] = t['music'] + 15
    t['hush'] = t['music'] + L('musica') + 1
    t['peek'] = t['hush'] + 24
    t['arrive_end'] = t['hush'] + 36
    t['ask'] = t['arrive_end'] + 34
    t['far'] = t['ask'] + 22
    t['turn'] = t['ask'] + L('maestro') + 3
    t['fume'] = t['turn'] + 9
    t['notice_end'] = t['turn'] + 27
    t['over'] = t['notice_end'] + 26
    t['there'] = t['notice_end'] + 40
    t['march_end'] = t['notice_end'] + 50
    t['whack'] = t['march_end'] + 26
    t['jolt'] = t['whack'] + 22
    t['yell'] = t['jolt'] + 22
    t['house'] = t['yell'] + 45                  # "We have an AUDIENCE!"
    t['sore'] = t['yell'] + L('despierten') + 2
    t['wake_end'] = t['sore'] + 24
    t['moment'] = t['wake_end'] + 8
    t['hats'] = t['moment'] + L('momentito') + 3
    t['horns'] = t['hats'] + 16
    t['shades'] = t['horns'] + 16
    t['tap'] = t['shades'] + 22
    t['snore'] = t['tap'] + 18
    t['gordo'] = t['snore'] + 12
    t['oh'] = t['gordo'] + 26
    t['wait_end'] = t['oh'] + 25
    t['too'] = t['wait_end'] + 4
    t['boot'] = t['too'] + L('gordo') + 1
    t['set'] = t['boot'] + 27
    t['kick_end'] = t['set'] + 32
    b.update({'call.' + k: int(v) for k, v in t.items()})
    # scene 3 (2026-12-24, the user: "we spend a minute of him showing off"; boss/AuraScene): the guitar's intro round and round (boss/Song.OPENING)
    # under his apology, and he has the whole bowl up: a hand to his ear, once round them, up with them, WILD; and one girl: a smirk, a
    # spin, a rose in his teeth, a wink, up it goes; "Now, where were we?", and the singer's first word
    song = json.load(open(os.path.join(ASSETS, 'song/cancion.json')))
    part = {q['id']: (q['length'] * 20 / q['beats'], q['beats']) for q in song['segments']}
    begins, at_ = [], 0.0                          # (when each part of the opening comes in, ticks from the downbeat, and how long its beats are)
    for name, beats_ in OPENING:
        begins.append((at_, part[name][0]))
        at_ += part[name][0] * beats_
    fight = int(round(at_))
    bar = lambda n: int(round(begins[0][0] + begins[0][1] * n)) - SHOWTIME        # beat n from the downbeat, on P2_APOLOGY's clock: the scene's own
    b['apology.line'] = 28                       # (he is still on his way over)
    b['apology.poor'] = b['apology.line'] + 43   # "Such POOR hospitality."
    b['apology.guest'] = b['apology.line'] + 78  # "...making my guest wait like that."
    for k, n in (('drop', 0), ('singer', 2.5), ('ear', 5), ('circle', 9), ('sea', 13), ('ole', 16), ('play', 19), ('gather', 22.5), ('boom', 28), ('sky', 29.5)):
        b['aura.' + k] = bar(24 + n)
    b['aura.listen'] = b['aura.ear'] + 2
    b['aura.wild'] = b['aura.boom'] - 27           # (its last word, on the downbeat)
    for k, n in (('solo', 0), ('smirk', 2.5), ('spin', 5), ('land', 7), ('wink', 9), ('ting', 9.5), ('take', 11.25), ('toss', 12.25), ('catch', 14.75), ('faint', 16), ('where', 18)):
        b['aura.' + k] = bar(56 + n)
    b['aura.fly'], b['aura.near'] = b['aura.toss'] + 5, b['aura.catch'] - 9
    b['aura.fight'] = fight - SHOWTIME
    b['song.fight'] = fight
    b['apology.end'] = b['aura.drop']
    b['hype.total'], b['rose.total'] = b['aura.solo'] - b['aura.drop'], b['aura.where'] - b['aura.solo']
    b['resume.line'], b['resume.total'] = 2, b['aura.fight'] - b['aura.where']
    # phase three (half health), reworked 2026-10-04 (the user: "make him look weaker, like he is taking a beating"). The
    # knockback: flung (14), the crash and the skid (to 26), flat on his back, chest heaving; an arm pushes him up and gives
    # way (knock.fall), he rolls onto his side and gets a knee under him (knock.knee): "Hhh... that one... HURT." and the
    # lip wiped; up, swaying (knock.up)
    b['knock.fall'] = 54
    b['knock.knee'] = 76
    b['knock.hurt'] = 84
    b['knock.up'] = b['knock.hurt'] + L('p3_hurt') + 8
    b['knock.end'] = b['knock.up'] + 24
    # the glare, through his eyes: everything swimming, the band's song muffled in his ears ("What... is that... NOISE?"),
    # the blur pulled into focus on the band stand as his eyes zoom in on them (glare.focus); they see him staring and stop
    # dead, scared (glare.scare: the record grinds to a halt), a maraca rolls; then his face, furious: "This is NOT my
    # style... who do you think I AM?!" A beat. "Let me show you how to REALLY play."
    b['glare.noise'] = 34
    b['glare.focus'] = b['glare.noise'] + L('p3_noise') + 6
    b['glare.scare'] = b['glare.focus'] + 30
    b['glare.maraca'] = b['glare.scare'] + 14
    b['glare.face'] = b['glare.scare'] + max(34, BL('p3_stop') - 6)      # the singer's "...he is LOOKING at us" first
    b['glare.notstyle'] = b['glare.face'] + 10
    b['glare.realplay'] = b['glare.notstyle'] + L('notstyle') + 14
    b['glare.end'] = b['glare.realplay'] + L('realplay') + 10
    # looming over the singer: "Give me THAT." and the guitar ripped out of his hands on the last word
    b['snatch.gimme'] = 6
    b['snatch.grab'] = max(18, b['snatch.gimme'] + L('gimme') - 6)
    b['snatch.end'] = b['snatch.grab'] + 46         # holds on the band cowering after the rip
    # in the spotlight: the serenade is the song's first 18 s (guitar and voice), the last chord left ringing
    ps = json.load(open(os.path.join(ASSETS, 'song/para_siempre.json')))
    seren = next(s['length'] for s in ps['segments'] if s['id'] == 'serenade')
    pickup = next(s['length'] for s in ps['segments'] if s['id'] == 'pickup')
    # (2026-12-24, scene 4 of docs/FIGHT_CUTSCENES_HANDOFF.md: boss/GodScene) P3_RETURN: one hand and the stadium is silent (quiet.hand, quiet.still); eight
    # steps back to the middle, and each puts out an eighth of the lights (quiet.walk)
    b['quiet.hand'], b['quiet.still'], b['quiet.walk'], b['quiet.end'] = 14, 24, 54, 158
    # P3_BLACKOUT: nothing; the spotlight (gold.spot); dust and a tumbleweed through it (gold.weed); in through the dust to him, his head down (gold.push);
    # his hand comes to the strings (gold.hand)
    b['gold.spot'], b['gold.weed'], b['gold.push'], b['gold.hand'], b['gold.end'] = 26, 34, 66, 98, 118
    # P3_SERENADE (2026-12-24, the second time, the user: "make it a lot better by him playing the song"): the gold is the song's. Each of the record's own strums
    # (hit1 ..) puts it further over him and lights another ring of the sun on the sand; his voice comes in (sing) and his eyes are open, and he is off the ground;
    # the pickup (pick): everything in the bowl is drawn in to him; and on the downbeat the whole band comes in on (last): the wings, and the stadium goes up
    of = lambda sec: 4 + int(round(sec * 20))
    b['serenade.start'] = 4
    for i, sec in enumerate((.32, 1.52, 4.36, 5.72, 7.16, 9.68, 15.8, 16.92)):
        b['serenade.hit%d' % (i + 1)] = of(sec)
    b['serenade.sing'], b['serenade.pick'] = of(11.6), of(seren)
    b['serenade.last'] = of(seren + pickup)
    b['serenade.end'] = b['serenade.last'] + 44
    # P3_ASCEND: his song goes on, the whole band dragged along by it: the stands (crowd), the trumpets (horns), the band (band), once round him up there (round); his
    # fist shuts and there is not a sound (fist); he is on the sand (down); "No more games, amigo. Behold... the POTATO GOD." (god, word: all of it again)
    b['ascend.crowd'], b['ascend.horns'], b['ascend.band'], b['ascend.round'] = 0, of(23.24) - b['serenade.end'], 38, 80
    b['ascend.fist'] = b['ascend.round'] + 58
    b['ascend.down'] = b['ascend.fist'] + 9
    b['ascend.god'] = b['ascend.down'] + 12
    b['ascend.word'] = b['ascend.god'] + 50
    b['ascend.end'] = b['ascend.god'] + L('p3_god') + 32
    b['verdict.line'] = 8
    b['verdict.end'] = b['verdict.line'] + L('mystyle') + 6
    # over his shoulder without looking (toss.throw); the singer has it (toss.catch)
    b['toss.throw'], b['toss.catch'], b['toss.end'] = 20, 42, 66
    # P3_TO_CAR: two fingers (car.whistle); somewhere behind the gate an engine coughs; in it comes, stops crooked (car.stop), and its bumper falls off
    b['car.whistle'], b['car.cough'], b['car.in'], b['car.stop'], b['car.bumper'], b['car.look'], b['car.end'] = 14, 34, 46, 120, 134, 146, 168
    # P3_CRUSH: a pat on the roof, "It's about time I gave this thing an upgrade."; up in one hand (crush.lift .. lifted), "Out with the OLD..."; the fist
    # shuts, a fold on each drum (crush.fold1 ..); a ball in his palm, and not a sound (crush.palm); over his shoulder unseen (crush.flick); the Skyline
    # unfolds round it, slowly (crush.unfold .. open), and comes down (crush.end)
    b['crush.upgrade'] = 4
    b['crush.lift'] = b['crush.upgrade'] + L('upgrade') + 2
    b['crush.lifted'] = b['crush.lift'] + 18
    b['crush.out'] = b['crush.lifted'] + 2
    for i in range(5):
        b['crush.fold%d' % (i + 1)] = b['crush.out'] + L('p3_out') + 8 + 10 * i
    b['crush.palm'] = b['crush.fold5'] + 14
    # (2026-12-24, the user: "it just looks like he has the car like nothing happened ... make it epic") his fist shuts on it and it is purple between his fingers
    # (crush.fist); straight up (crush.flick); it hangs there (crush.hang), and the sky puts a car together: four bolts, a piece of it on each (crush.bolt1 .. 4);
    # all of it (crush.open); its lamps, its engine (crush.lamps); and down it comes (crush.drop .. end)
    b['crush.fist'] = b['crush.palm'] + 18
    b['crush.flick'] = b['crush.fist'] + 26
    b['crush.hang'] = b['crush.flick'] + 14
    for i, d in enumerate((6, 16, 25, 32)):
        b['crush.bolt%d' % (i + 1)] = b['crush.hang'] + d
    b['crush.unfold'] = b['crush.bolt1']
    b['crush.open'] = b['crush.bolt4'] + 8
    b['crush.lamps'] = b['crush.open'] + 14
    b['crush.drop'] = b['crush.lamps'] + 26
    b['crush.end'] = b['crush.drop'] + 11
    # P3_SHOWCAR: it lands behind him and he does not turn round; it lights its tyres where it stands (burn), goes (launch), round him sideways once and a half with
    # the sand burning purple behind it, and round itself twice onto its mark (spin .. stop: at his hand). "...and in with the NEW."; its purple comes on and the
    # whole bowl with it (glow); one smudge wiped off
    b['showcar.burn'], b['showcar.launch'], b['showcar.spin'], b['showcar.stop'] = 12, 30, 116, 144
    b['showcar.line'] = b['showcar.stop'] + 12
    b['showcar.glow'] = b['showcar.line'] + L('p3_new') + 5
    b['showcar.smudge'] = b['showcar.glow'] + 44
    b['showcar.end'] = b['showcar.smudge'] + 34
    # P3_GO: round on the band, all of him, on "What are you WAITING for?!" (go.turn: the take has .78 s of breath before it); the word (go.go): his arm, his wings
    # (2026-12-24, the user: "the mariachi singer should be scared and have the camera on them because Papon is mad at them and theyre all scared") He turns round and says
    # nothing; the singer (go.turn + 14); then he says it, and all of them under it (go.all, on "WAITING")
    b['go.turn'], b['go.line'] = 4, 34
    b['go.all'], b['go.go'] = b['go.line'] + 32, b['go.line'] + 51
    # (2026-12-28, the user: "the mariachi need to gather themselves quickly and the maestro needs to put on his glasses quickly before they play") his face on the word;
    # all of them at once, hats, collars, instruments (go.scramble); and the maestro, his glasses out and on (go.shades); then the first note
    b['go.scramble'], b['go.shades'] = b['go.go'] + 15, b['go.go'] + 42
    b['go.end'] = b['go.go'] + 72
    b['dance.drop'] = int(round(pickup * 20))
    b['dance.line'] = b['dance.drop'] + 122             # (the whole bowl and the name of his song, long enough to read: client/TitleCard; 2026-12-28, the user: "on screen too short", it was 66)
    b['dance.end'] = b['dance.line'] + L('dance') + 16
    # ---- phase four: the Final Guardian's awakening, every beat from his lines (PaponBossEntity.tickP4*, client/Cinematic,
    # client/MuertosSky, gen_boss_anims b_p4_*). (2026-10-04, retaken: the user found scenes too fast to carry what they mean, so
    # every line gets room after it, and the story is longer: the throne kept warm, the prophecy, Moctezuma.) The stands are
    # dead silent from the fall to the souls; he is badly hurt, panting.
    # P4_FALL: thrown flat (lands t14), a long moment on his back panting, up on an elbow, finds the scar: "Huh... it reopened..."
    b['p4.land'] = 14
    b['p4.elbow'] = 60
    b['p4.look'] = 80
    # (2026-12-24, second version) it tears open an end at a time (p4.rip); and the singer: his jaw (p4.jaw), his shades down his nose (p4.slide), off it (p4.off), on the
    # boards (p4.tink)
    b['p4.rip'] = 90
    b['p4.scar'] = 122
    b['p4.jaw'] = b['p4.scar'] + L('p4_scar') + 4
    b['p4.slide'], b['p4.off'] = b['p4.jaw'] + 20, b['p4.jaw'] + 42
    b['p4.tink'] = b['p4.off'] + 9
    b['p4.fall_end'] = b['p4.tink'] + 22
    # P4_RISEUP: up in two goes, the cough of blood, a breath, "Do you want to know how I got this scar?"
    b['p4.knee'] = 22
    b['p4.cough'] = 52
    b['p4.howgot'] = 92
    b['p4.riseup_end'] = b['p4.howgot'] + L('tale_howgot') + 26
    # P4_IGNIS: the reach behind his back, Ignis's head out, held up beside his face for the line, thrown down; at you
    b['p4.head_out'] = 26
    b['p4.ignis'] = 50
    # (2026-12-24, second version: no smoke for him, he is not in the prophecy) tossed on "but nothing notable" (p4.toss) and caught; "Did he say anything about me?"; a smirk
    # (p4.smirk); "Of course he did. He can't keep my name out of his mouth."; and over his shoulder with it
    b['p4.toss'], b['p4.catch'] = b['p4.ignis'] + 82, b['p4.ignis'] + 98
    b['p4.askme'] = b['p4.ignis'] + L('p4_ignis') + 14
    b['p4.smirk'] = b['p4.askme'] + L('tale_askme') - 2
    b['p4.ofcourse'] = b['p4.smirk'] + 20
    b['p4.throw'] = b['p4.ofcourse'] + L('tale_ofcourse') + 2
    b['p4.thud'] = b['p4.throw'] + 13
    b['p4.ignis_end'] = b['p4.thud'] + 18
    # P4_PROPHECY (2026-12-24, the user: "He could just say it and we get better shots of it"): he leaves the head where it lies and walks over to the band's stage, "Ten
    # thousand years..." on the way; turns round (p4.stop1), up onto the edge of it (p4.hop, p4.sat), and a long breath. "You see that throne up there? I never sat on it."
    # (p4.throne; a thumb over his shoulder, no look). "Not one time." (p4.once)
    b['p4.years'] = 14
    b['p4.go1'], b['p4.stop1'] = 6, 132
    b['p4.hop'] = b['p4.stop1'] + 22
    b['p4.sat'] = b['p4.hop'] + 10
    b['p4.throne'] = b['p4.sat'] + 44
    b['p4.once'] = b['p4.throne'] + ONCE
    # the coupon he called a fraud, out of his wing (p4.coupon_out): "I knew it was real, the moment I saw it. I had to see... if YOU were."
    b['p4.coupon_out'] = b['p4.throne'] + L('tale_throne') + 30
    b['p4.coupon'] = b['p4.coupon_out'] + 34
    b['p4.you'] = b['p4.coupon'] + int(round(lengths.get('tale_coupon/1', 3.9) * 20))                                      # "...if YOU were.", a breath before it
    b['p4.coupon_away'] = b['p4.coupon'] + L('tale_coupon') + 18
    b['p4.prophecy_end'] = b['p4.coupon_away'] + 22
    # P4_THRONE: Moctezuma, on the edge of that stage, and what each word of it cuts to: his gates, his gold (p4.gold), his city (p4.city), his throne (p4.seat), and
    # "they took everything" (p4.took), him alone under it. He gets down (p4.up, p4.landed): "I will not make his mistake...", and comes toward you (p4.go2);
    # the moon in the sky, dark (p4.moon); the mist rolls in and the light drains away while it is unlit; it lights (p4.moonlit) and night takes the arena; under it
    # "After all this time... the prophecy might finally be fulfilled."; "Ha..." and he turns round to it: "la luna knows it too."
    b['p4.moctezuma'] = 18
    b['p4.gates'] = b['p4.moctezuma'] + L('p4_moctezuma') + 24
    b['p4.gold'], b['p4.city'], b['p4.seat'], b['p4.took'] = (b['p4.gates'] + k for k in (36, 60, 74, 90))
    b['p4.up'] = b['p4.gates'] + L('p4_gates') + 38
    b['p4.landed'] = b['p4.up'] + 9
    b['p4.mistake'] = b['p4.landed'] + 24
    b['p4.go2'], b['p4.stop2'] = b['p4.mistake'] + 34, b['p4.mistake'] + 100
    b['p4.moon'] = b['p4.mistake'] + L('p4_mistake') + 24
    b['p4.moonlit'] = b['p4.moon'] + 104
    b['p4.prophecy'] = b['p4.moonlit'] + 74                                  # (it lights, and it is heard: nobody speaks over that)
    b['p4.lunaknows'] = b['p4.prophecy'] + L('p4_prophecy') + 24
    b['p4.throne_end'] = b['p4.lunaknows'] + L('p4_lunaknows') + 48
    # ---- scene 6 of docs/FIGHT_CUTSCENES_HANDOFF.md (2026-12-24; boss/GuardianScene). P4_BRETHREN: round to the stands, arms open; the two lines; the moon turns on
    # the last word
    # (2026-12-24, the user: "Its not dramatic enough and his voice lines dont pack a punch") He can hardly say it; and then he cries it out, a part at a time; and the moon hears
    P = lambda k, i: int(round(lengths.get('%s/%d' % (k, i), 1.5 * i) * 20))
    b['p4.call'] = 30
    b['p4.sisters'], b['p4.people'], b['p4.alone'] = (b['p4.call'] + P('soul_call', i) for i in (1, 2, 3))
    b['p4.ask'] = b['p4.call'] + L('soul_call') + 30
    b['p4.hearts'], b['p4.yours'], b['p4.strength'] = (b['p4.ask'] + P('soul_ask', i) for i in (1, 2, 3))
    b['p4.turn'] = b['p4.ask'] + L('soul_ask') + 10
    b['p4.brethren_end'] = b['p4.turn'] + 46
    # P4_SOULS: the stands' (GuardianScene.STANDS), the band's one after another (GuardianScene.soulAt), and the singer's last: he looks up and nods, Papon nods back, it
    # goes; then what he feels, and everything that gives light goes into him with it (p4.dark)
    # they look at each other; theirs go (GuardianScene.STANDS); his band's, a face at a time and quicker and quicker (GuardianScene.CUTS); and the singer, who does not flinch
    b['p4.band'] = 342
    b['p4.singer'] = b['p4.band'] + 192
    b['p4.nod1'] = b['p4.singer'] + 42
    b['p4.nod2'] = b['p4.nod1'] + 40
    b['p4.last'] = b['p4.nod2'] + 40
    b['p4.shut'] = b['p4.last'] + 24
    b['p4.zoom'] = b['p4.shut'] + 30
    b['p4.dark'] = b['p4.zoom'] + 13
    b['p4.souls_end'] = b['p4.dark'] + 1
    # P4_HALFBAKED. Black, and his heart, for as long as anybody can stand it; the line; it comes to him out of the dark, and there is somebody there; "I am Papon."; shut; his
    # heart, slower, and it stops; nothing at all; and "The Final Guardian."
    b['p4.halfbaked'] = 156
    b['p4.streaks'] = b['p4.halfbaked'] + L('soul_baked') + 12
    b['p4.eyes'] = b['p4.streaks'] + 112
    b['p4.iam'] = b['p4.eyes'] + 18
    b['p4.close'] = b['p4.iam'] + L('soul_iam') + 10
    b['p4.stop'] = b['p4.close'] + 74
    # (the flowers round them first, burnt into the dark a petal at a time (GuardianScene.petal); then the eyes; and then he says it)
    b['p4.petals'] = b['p4.stop'] + 38
    b['p4.eyes2'] = b['p4.petals'] + 58
    b['p4.guardian'] = b['p4.eyes2'] + 20
    b['p4.flash'] = b['p4.guardian'] + L('soul_final') + 4
    # the whole house; his band; and him, down on one knee in the middle of it: his face, his back, his wings; up (p4.rises); at us (p4.smirk6)
    b['p4.crowd'] = b['p4.flash'] + 62
    b['p4.hyped'] = b['p4.crowd'] + 40
    b['p4.kneel'] = b['p4.hyped'] + 44
    b['p4.back'] = b['p4.kneel'] + 70
    b['p4.wings'] = b['p4.back'] + 34
    b['p4.title'] = b['p4.wings'] + 26
    b['p4.rises'] = b['p4.back'] + 182                  # (his back and the name over it: client/TitleCard, WINGS before p4.wings to here)
    b['p4.smirk6'] = b['p4.rises'] + 64
    b['p4.halfbaked_end'] = b['p4.smirk6'] + 66
    # P4_BOW: the bow (GuardianScene.BOW_*: formed 8, loosed 66, the moon struck 76). (2026-12-24, the user: "it's too sudden ... he shoots the moon, it opens its skull mouth and then the
    # serpents come out of it and circle the whole arena in the sky") Nothing, for a second and a half; its teeth part (p4.jaw6), a crack of light, and it opens, slowly, all the way
    # (p4.gape); and there is somebody in there: two eyes, and two more (p4.inside)
    b['p4.jaw6'] = 104
    b['p4.miren'] = b['p4.jaw6'] + 42
    b['p4.gape'] = b['p4.jaw6'] + 78
    b['p4.inside'] = b['p4.gape'] + 14
    b['p4.bow_end'] = b['p4.inside'] + 50
    # P4_SERPENTS (2026-12-24, the user: "make the serpents coming out a lot more cinematic and suspenseful and a feeling of something huge and powerful"): "QUETZALCOATL!", and nothing;
    # and then the ground (p4.rumble); and it comes out of the moon, slowly, and stops, and looks at them (p4.out1), and says so, and goes (GuardianScene.HOLD). "KUKULCAN!", and that one does
    # not wait (p4.out2). Round the arena one way and the other, until it is all inside the two of them (p4.around, seen from over it); "Come down...", and they do
    b['p4.quetzal'] = 6
    b['p4.rumble'] = b['p4.quetzal'] + L('p4_quetzal') + 2
    b['p4.out1'] = b['p4.rumble'] + 34
    b['p4.kukul'] = b['p4.out1'] + 139 - 4 - L('p4_kukul')
    b['p4.out2'] = b['p4.out1'] + 139
    b['p4.over'] = b['p4.out2'] + 60
    b['p4.around'] = b['p4.over'] + 78
    b['p4.meet'] = b['p4.around'] + 74
    b['p4.plunge'] = b['p4.meet'] + L('p4_meet') - 4
    b['p4.serpents_end'] = b['p4.plunge'] + 46
    # P4_TALKING
    b['p4.talking'] = 6
    b['p4.talking_end'] = b['p4.talking'] + L('p4_talking') + 14
    # P4_TOBAND: his band, getting each other ready for it: two by two; all of them; and there he comes
    b['p4.nacimos'] = 8
    b['p4.huesos'] = b['p4.nacimos'] + BL('p4_nacimos')
    b['p4.bump'] = b['p4.huesos'] + BL('p4_huesos') + 6
    b['p4.ultima'] = b['p4.bump'] + 20
    b['p4.comes'] = b['p4.ultima'] + BL('p4_hype_last') + 8
    b['p4.toband_end'] = b['p4.comes'] + 88
    # P4_HONOR: soft, to the band. Their goodbyes: a fiddler and his brother, and they hold each other (p4.hug); Gordo, and everybody he can get his arms round (p4.ven); two of the
    # trumpets (p4.quiero). The man who leads them has not turned round (p4.leads); "Muchachos... let us make our people proud." (p4.orgullo); they let go, and stand up straight,
    # and take off to him (p4.maestro). He plays, on his own (p4.solo); and they are all in it (p4.song: the record's downbeat)
    b['p4.honor'] = 10
    # ("it has been an honor..."; "But I need you...")
    b['p4.been'], b['p4.need'] = (b['p4.honor'] + P('p4_honor', i) for i in (1, 2))
    b['p4.farewell_a'] = b['p4.honor'] + L('p4_honor') + 8
    b['p4.farewell_b'] = b['p4.farewell_a'] + BL('p4_honor_a')
    b['p4.hug'] = b['p4.farewell_b'] + 40
    b['p4.ven'] = b['p4.farewell_b'] + BL('p4_honor_b') + 24
    b['p4.quiero'] = b['p4.ven'] + 62
    b['p4.leads'] = b['p4.quiero'] + 64
    b['p4.orgullo'] = b['p4.leads'] + 30
    b['p4.maestro'] = b['p4.orgullo'] + BL('p4_orgullo') + 10
    b['p4.nod'] = b['p4.maestro'] + 54
    b['p4.solo'] = b['p4.nod'] + 26
    # (his last song's time: 24 beats to a pass of its brass. He has eight of them to himself; the scene goes on for six, and everything they dance is on them)
    beat = 11.3778 * 20 / 24
    b['p4.song'] = b['p4.solo'] + int(round(8 * beat))
    b['p4.honor_end'] = b['p4.song'] + int(round(6 * beat))
    # P4_MUCHACHAS: "Hey! Where are my muchachas?"; two claps, and up they come, two and two, either side of him, all the way out to the middle (p4.middle); his hand out, and
    # there she is (p4.her). A basic (p4.step), round under his hand (p4.twirl), and he has her (p4.holds): "This was never a fight, amigo. It is a dance. Keep up with me..." down she
    # goes (p4.dip) "...or fall." (p4.falls)
    on = lambda n: int(round(n * beat))
    b['p4.muchachas'] = 4
    b['p4.clap'] = on(7)
    b['p4.rise'] = on(8)
    b['p4.half'] = on(13)
    # (2026-12-25, the user: "he says it too sudden so they speak on top of each other": "I still got it!" was not over. Round she goes three beats sooner; he has her, and holds
    # her, and looks at you; and then he says it)
    b['p4.middle'] = on(19)
    b['p4.her'] = on(20)
    b['p4.step'] = on(24)
    b['p4.twirl'] = on(28)
    b['p4.twirl_line'] = on(29)
    b['p4.holds'] = on(34)
    b['p4.never'] = on(38) - 10
    # (p4.lead: what the two of them do goes by: out along his arm two and a half seconds after it, on "DANCE"; and down on "Keep up"; and he lets go on "FALL")
    b['p4.lead'] = b['p4.never'] + P('p4_dance', 1) - 41
    b['p4.dip'] = b['p4.never'] + P('p4_dance', 2) + 3
    b['p4.falls'] = b['p4.never'] + P('p4_dance', 3) + 29
    b['p4.muchachas_end'] = b['p4.never'] + L('p4_dance') + 6
    # P4_GOODTIME (the user: "it should be like COME ON... SHOW ME A GOOD TIME ... have the show me a good time be the last but keep the zoom in and the eye glint, but keep the music playing"):
    # "COME ON!!!", and the house answers him (p4.erupt); in at his face, "SHOW ME... A GOOD TIME!!!" (p4.show), and at his eyes, a glint, and the first sung word (p4.go). Nothing stops
    b['p4.goodtime'] = 10
    b['p4.show'] = b['p4.goodtime'] + P('p4_goodtime', 1)
    b['p4.erupt'] = b['p4.show'] - 29
    b['p4.glint'] = b['p4.goodtime'] + L('p4_goodtime') - 4
    b['p4.go'] = b['p4.glint'] + 14
    # passes of the song's brass intro from the downbeat to the fight; what is left over of the last of them goes to his eyes (p4.glint and on), so that the singer
    # comes in just as he finishes
    try:
        intro = json.load(open(os.path.join(ASSETS, 'song/persona_ideal.json')))['segments'][0]['length'] * 20
        need = (b['p4.honor_end'] - b['p4.song']) + b['p4.muchachas_end'] + b['p4.go']
        b['p4.passes'] = max(1, int(math.ceil((need - 14) / intro)))
        spare = max(-14, int(math.floor(b['p4.passes'] * intro - need)))
        b['p4.go'] += spare
        print('p4: %d passes, %d ticks to spare' % (b['p4.passes'], spare))
    except (OSError, KeyError, IndexError):
        b['p4.passes'] = 2
    def band_parts(line):
        try:
            return json.load(open(os.path.join(ASSETS, 'voice/band.json'), encoding='utf-8'))['parts'][line]
        except (OSError, KeyError):
            return [0, 2, 4, 6]
    # scene 7, his death (boss/DeathScene), its third version (2026-12-25, the user: "too fast pacing and doesn't pause", "there is no build up to what is going on")
    def run(t, *steps):
        """Each beat, and how long till the next."""
        for beat, gap in steps:
            b['end.' + beat] = t
            t += gap
        return t
    # the last blow: onto his back, slowly; nobody makes a sound; his own face; a hand that is not there; the throne, upside down; over onto his front, and to it
    run(0, ('fly', 58), ('land', 46), ('slid', 46), ('stands', 54), ('band', 8), ('slip', 52), ('face', 74), ('lift', 32), ('knows', 62), ('above', 56), ('look', 64), ('notyet', L('death_notyet') - 6), ('roll', 46), ('crawl', 8), ('drag1', 38), ('drag2', 38),
        ('drag3', 40), ('wrist', 8), ('wrist1', 16), ('slides', 9), ('flat', 74), ('pov', 62), ('run1', 56), ('run2', 24), ('tip', 72), ('catch', 58), ('no', BL('p5_no') + 10), ('hands', 34), ('sniff', 56), ('fall_end', 0))
    # who it is (the user: "too quick ... splice it up by two drum beats", "we want to be the exact frame just change"): a drum every DRUM ticks, and it changes on every second one of them:
    # him, you, him; and then it is you
    run(22, ('step1', 20), ('step2', 20), ('step3', 26), ('up', 48), ('see', 50), ('flash', 36), ('flash1', 36), ('flash2', 36), ('it', 26), ('itsyou', L('death_itsyou') + 22), ('goes', 10), ('what', BL('p5_what') + 24), ('warrior', L('death_warrior') + 16),
        ('lookyou', 56), ('you_end', 0))
    b['end.face_you'] = b['end.itsyou'] + P('death_itsyou', 1)          # ("...it's YOU.")
    # what that means
    run(0, ('talk', 18), ('waited', L('death_waited') + 22), ('weep', 58), ('mine', 8), ('time', L('death_time') + 14), ('nods', 50), ('worry', 30), ('guardian', L('death_guardian')), ('goodbye_end', 0))
    b['end.noteven'] = b['end.guardian'] + P('death_guardian', 1)
    # the light goes on, in the middle of a word; and off; and then it does not stop
    # (2026-12-25, the user: "not intense enough and the serpents are just going random ... have them come down to the arena and start destroying it": boss/DeathScene.KEYS has each blow
    # of it on one of these) the first goes through the sand (strike1); the other along the top of the stands (rake); the first comes up out of the stage's side (burst); both of
    # them through everything (wild, ruin)
    run(0, ('day', 44), ('dark', 42), ('begun', L('death_begun') + 22), ('quake', 34), ('strike1', 50), ('fear', 26), ('rake', 48), ('bandfear', 20), ('burst', 42), ('happening', BL('p5_happening') + 10), ('frost', 44), ('hurrying', 6), ('hurry', L('death_hurry') + 8),
        ('wild', 26), ('strike2', 58), ('ruin', 84), ('point', 8), ('take', L('death_take') + 8), ('go', L('death_go') + 14), ('steps', 50), ('climb', 70), ('slow1', 50), ('climb2', 48), ('slow2', 60), ('turnhim', 14), ('heave1', 40), ('heave2', 40), ('heave3', 58),
        ('beside', 84), ('climb3', 60), ('slow3', 46), ('climb4', 58), ('loose_end', 0))
    # you sit; the whole of it shakes, and stops; one of them moves; up, round each other; down on you; and it goes out from there over everybody
    run(8, ('turn', 52), ('sit', 6), ('pulse', 24), ('still', 58), ('tears', 48), ('bowed', 46), ('his', 52), ('look1', 40), ('heads', 70), ('rise', 76), ('tight', 66), ('storm', 50), ('eye', 44), ('stop', 34), ('dawn', 34), ('himback', 36), ('round', 20), ('back', 60), ('sky', 62), ('guard', 88), ('throne_end', 0))
    # his last song: he asks for it, and it begins on his singer's first chord (end.song); its first word is at 52.8 s and the credits take it up at 90.35 s
    # (the user: "the maestro goes in front of papon crying a lot ... he's stoic but he can't keep it in") he asks for it; his maestro comes round in front of him, on his knees; which one;
    # he knows which; and he cannot; one voice, and then the whole house, his name (DeathScene.CHANT to a call); we'll be fine; the maestro, to twelve men in tears; their hats
    t = run(44, ('suits', L('death_suits') + 16), ('yousit', 56), ('asks', 12), ('play', L('death_play') + 12), ('round_', 64), ('which', BL('p5_song') + 16), ('smile', 30), ('one', L('death_one') + 34), ('breaks', 26), ('cant', BL('p5_cant') + 18),
            ('name', 92), ('few', 72), ('all', 72), ('names', 70), ('lifts', 76), ('fine', L('death_fine') + 34), ('stands_up', 64), ('men', BL('p5_men') + 24), ('bandhats', 70), ('fetch', 104), ('song', 0))
    b['end.sings'] = b['end.men'] + int(22 * band_parts('p5_men')[2])            # ("And when a mariachi cries...")
    # (the user: "maybe have him break down a little and lose his eyes and then say "He sings"") his eyes shut (shuts), and it has him; and he has hold of himself again (hesings)
    b['end.hesings'] = b['end.men'] + int(22 * band_parts('p5_men')[3])
    b['end.shuts'] = b['end.hesings'] - 60
    # he counts them in, on the song's own beat (gen_band_voice.COUNT: a word every 26 ticks, the first 13 into it; the fifth would be the song's own first beat, 13 into that), and goes to him, on his feet (leaves), and down beside him (kneels)
    b.update({'end.count': t - 104, 'end.leaves': t + 26, 'end.kneels': t + 116})
    # the song has it from there: only that, nothing over it but what he says to you
    b.update({'end.listen': t + 156, 'end.weeping': t + 240, 'end.hats': t + 326, 'end.cry': t + 416, 'end.petal': t + 500, 'end.wide': t + 600, 'end.last': t + 700})
    run(b['end.last'], ('last', 26), ('warm', L('death_warm') + 40), ('amigo', 0))       # (two seconds, only the guitar)
    # (the user: "too long of a shot on him after he says amigo, maybe ... his blood being turned into flowers"; "the flowers never fly by the throne") it opens (turns), and they go up past you (drift)
    b['end.turns'] = b['end.amigo'] + 44
    b['end.drift'] = b['end.turns'] + 92
    # what is under him: the coupon, as far as what it is good for, and the keys; and, after a good while, one last breath of wind, for what he wrote on it (gust); and a good while of that
    b.update({'end.word': t + 1056, 'end.faces': t + 1186, 'end.gone': t + 1344, 'end.alone': t + 1330, 'end.past': t + 1376, 'end.pile': t + 1424, 'end.coupon': t + 1482, 'end.gust': t + 1594, 'end.thanks': t + 1622, 'end.black': t + 1752, 'end.farewell_end': t + 1807})
    # scene 8, his ghost's truck (boss/ShopScene)
    b.update({'open.touch': 58, 'open.light': 60, 'open.rise': 82, 'open.see': 128, 'open.late': 146})
    t = b['open.late'] + L('open_late') + 12
    for beat, gap in (('coupon', 32), ('read', 36), ('real', L('open_real') + 14), ('took', 22), ('cook', 24), ('flip', 26), ('give', 16), ('given', 36), ('little', 58), ('out', 30), ('fake', 36), ('half', 20), ('blank', 28),
                      ('fraud', L('open_fraud') + 9), ('tremble', 44), ('back', 28), ('house', L('open_house') + 6), ('wide', 84), ('end', 0)):
        b['open.' + beat] = t
        t += gap
    return b


def hold():
    """PAUSED put into the built lines that do not have it yet: the audio, and every track of it."""
    path = os.path.join(ASSETS, 'voice/boss2.json')
    data = json.load(open(path, encoding='utf-8'))
    for line, (at, more, whole) in PAUSED.items():
        d, f = data['lines'][line], os.path.join(ASSETS, 'sounds/voice/boss2/%s.ogg' % line)
        if d['len'] > whole - .3:
            continue
        y, sr = soundfile.read(f)
        i, n = int(at * sr), int(more * sr)
        y = np.concatenate([y[:i], np.zeros((n,) + y.shape[1:]), y[i:]])
        soundfile.write(f, y, sr, format='OGG', subtype='VORBIS')
        r = data['rate']
        for k in ('env', 'pitch', 'accent'):
            j = min(len(d[k]), int(at * r))
            d[k] = d[k][:j] + [0] * int(round(more * r)) + d[k][j:]
        d['mouth'] = [[round(m[0] + more, 3)] + list(m[1:]) if m[0] >= at else m for m in d['mouth']]
        d['len'] = round(len(y) / sr, 3)
        print(line, d['len'])
    with open(path, 'w', newline='\n') as f:
        json.dump(data, f, separators=(',', ':'))


def taken(line, k):
    """A take's audio, cut by hand where CUT says so."""
    y, sr = load_mono(take_path(*BORROWED.get((line, k), (line, k))))
    if (line, k) in FROM:
        y, f = y[int(FROM[line, k] * sr):].copy(), int(0.01 * sr)
        y[:f] *= np.linspace(0, 1, f)
    if (line, k) in SOFTER:
        from scipy.signal import butter, sosfiltfilt
        y = (y - (1 - 10 ** (-SOFTER[line, k] / 20)) * sosfiltfilt(butter(2, 4500, btype='high', fs=sr, output='sos'), y)).astype(np.float32)
    if (line, k) in CUT:
        y, f = y[:int(CUT[line, k] * sr)].copy(), int(0.05 * sr)
        y[-f:] *= np.linspace(1, 0, f) ** 2
    return y, sr


def joined(line, meta):
    """A line of PARTS: every part's best take, brought to one loudness, joined with its gap. (audio, rate, {part: take}) or None."""
    import pyloudnorm
    out, takes, joined.starts, at = [], {}, [], 0
    for i, (_, _, gap) in enumerate(PARTS[line]):
        part = '%s.%d' % (line, i)
        info = meta.get(BORROWED.get((part, PICKED.get(part)), (part,))[0])
        if (part, PICKED.get(part)) in BORROWED:
            takes[part] = PICKED[part]
        elif not info or any(info.get(k) != v for k, v in signature(part).items()):
            return None
        else:
            takes[part] = pick(part, info)[0]
        y, sr = taken(part, takes[part])
        y = trim(y, sr, -36, 0.03, 0.12 if gap else 0.25)
        level = pyloudnorm.Meter(sr, block_size=min(0.4, 0.9 * len(y) / sr)).integrated_loudness(y)
        joined.starts.append(round(at / sr, 3))
        out += [y * 10 ** ((-20 + LIFT.get(part, 0) - level) / 20), np.zeros(int(gap * sr), np.float32)]
        at += len(y) + int(gap * sr)
    return np.concatenate(out).astype(np.float32), sr, takes


# a direction written for one line only, and the face he says it with (client/BossFace.MOODS)
FACES = {'itbegan': 'begun', 'encore': 'sly', 'wherego': 'angry', 'salsa': 'smug', 'overdead': 'cold'}


def build(meta, only=None):
    out_dir = os.path.join(ASSETS, 'sounds/voice/boss2')
    os.makedirs(out_dir, exist_ok=True)
    data = {'rate': RATE, 'lines': {}}
    lang_path = os.path.join(ASSETS, 'lang/en_us.json')
    lang = json.load(open(lang_path, encoding='utf-8'))
    sounds = read_sounds()
    built_path = os.path.join(ASSETS, 'voice/boss2.json')
    built = json.load(open(built_path, encoding='utf-8')).get('lines', {}) if os.path.exists(built_path) else {}
    # lines with no takes here (a fresh checkout has no cache) keep what is built; only lines gone from LINES go
    for k in [k for k in sounds if k.startswith('voice.boss2.') and k[len('voice.boss2.'):] not in LINES]:
        del sounds[k]
    for k in [k for k in lang if k.startswith('speech.papon.boss2.') and k[len('speech.papon.boss2.'):] not in LINES]:
        del lang[k]
    report = []
    for line, (text, mood) in LINES.items():
        info = meta.get(line)
        if only and line not in only:
            if line in built:
                data['lines'][line] = built[line]           # not asked for: as it is
            continue
        if line in SYNTH and line in built:
            data['lines'][line] = built[line]               # synthesized (tools/gen_p4_roar.py): its audio and tracks as they are
            continue
        if line not in FRESH and line in built and LINES[line][0] == lang.get('speech.papon.boss2.' + line):
            data['lines'][line] = built[line]               # as built (its audio untouched)
            continue
        parts = joined(line, meta) if line in PARTS else None
        if parts is None and (not info or any(info.get(k) != v for k, v in signature(line).items())):
            if line in built and LINES[line][0] == lang.get('speech.papon.boss2.' + line):
                data['lines'][line] = built[line]           # as built before (no takes in this checkout)
            else:
                print('  (no takes for %s yet)' % line)
            continue
        if parts:
            y, sr, takes = parts
            print('%s: %s' % (line, takes))
            k, key = 0, (0,)
            info = {'takes': [{'heard': ' '.join(meta[BORROWED.get((p, i), (p, i))[0]]['takes'][BORROWED.get((p, i), (p, i))[1]]['heard'] for p, i in takes.items())}]}
        else:
            k, key = pick(line, info)
            if k is None:
                continue
            y, sr = taken(line, k)
        if line in SMALL:
            import librosa
            y = librosa.resample(y, orig_sr=int(sr * SMALL[line]), target_sr=sr)
        if line in ACT:
            import voice_act
            y = voice_act.perform(trim(y, sr), sr, **ACT[line])
        # (the finale's: a take may open on a second of his reference's hiss, 45 dB down)
        # (the truck's: cut on the word itself. A breath before "...FRAUD!!!" left his mouth open 0.7 s before the sound: the user, 2026-12-24)
        y = loudness(head(trim(y, sr), sr) if line.startswith(('truck_', 'tequila_', 'tale_', 'last_', 'death_', 'open_', 'soul_')) or line in ('salud', 'p4_quetzal', 'p4_kukul', 'p4_meet') else trim(y, sr, -36, 0.08) if line.startswith('finale_') else trim(y, sr), sr)
        if line.startswith('finale_'):
            y = finale_master(y, sr)
        if line in HUSHED:
            a, b, f = int(HUSHED[line][0] * sr), min(len(y), int(HUSHED[line][1] * sr)), int(.03 * sr)
            y = y.copy()
            y[a:a + f] *= np.linspace(1, 0, f)
            y[a + f:b] = 0
        with tempfile.TemporaryDirectory() as tmp:
            wav = os.path.join(tmp, 'l.wav')
            soundfile.write(wav, y, sr, subtype='PCM_16')
            mouth = rhubarb(wav, SPOKEN.get(line, text) if line.startswith('p4_') else text)
        env, pitch, acc = tracks(y, sr)
        soundfile.write(os.path.join(out_dir, line + '.ogg'), y, sr, format='OGG', subtype='VORBIS')
        sounds['voice.boss2.' + line] = {'sounds': [{'name': 'papon:voice/boss2/' + line}]}
        lang['speech.papon.boss2.' + line] = text
        data['lines'][line] = {'len': round(len(y) / sr, 3), 'mood': FACES.get(mood, mood), 'mouth': mouth,
                               'env': [round(float(v), 3) for v in env], 'pitch': [round(float(v), 2) for v in pitch],
                               'accent': [round(float(v), 3) for v in acc]}
        if parts:
            # (seconds in, less what was cut off the front of it: `lengths`)
            from scipy.signal import correlate
            whole, q = parts[0][:int(1.5 * sr)], y[2000:10000]
            lead = (int(np.argmax(correlate(whole, q, 'valid'))) - 2000) / sr
            data['lines'][line]['parts'] = [round(max(0, v - lead), 3) for v in joined.starts]
        e = info['takes'][k].get('expr2') or expressiveness(y, sr)          # (a PICKED take was not measured)
        report.append('%-10s %5.2fs take %d  range %4.1f dyn %4.1f pauses %d bright %4d%s | %s' % (
            line, len(y) / sr, k, e['range'], e['dyn'], e['pauses'], e['bright'], '  CLIPPED' if key[0] else '', info['takes'][k]['heard']))
    json.dump(meta, open(meta_path(), 'w'), indent=1)          # with the expressiveness, for next time
    data['beats'] = beats(lengths(data))
    report.append('beats: ' + json.dumps(data['beats']))
    os.makedirs(os.path.join(ASSETS, 'voice'), exist_ok=True)
    with open(built_path, 'w', newline='\n') as f:
        json.dump(data, f, separators=(',', ':'))
    write_sounds(sounds)
    with open(lang_path, 'w', newline='\n', encoding='utf-8') as f:
        json.dump(lang, f, indent=2, ensure_ascii=False)
        f.write('\n')
    print('\n'.join(report))
    print(len(data['lines']), 'lines built')


def built_lines():
    """Lines already built into voice/boss2.json with their text unchanged (not taken again without --redo)."""
    path = os.path.join(ASSETS, 'voice/boss2.json')
    if not os.path.exists(path):
        return set()
    lang = json.load(open(os.path.join(ASSETS, 'lang/en_us.json'), encoding='utf-8'))
    return {k for k in json.load(open(path, encoding='utf-8')).get('lines', {})
            if k in LINES and lang.get('speech.papon.boss2.' + k) == LINES[k][0]}


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument('--redo', default='', help='comma-separated lines to take again')
    ap.add_argument('--build', action='store_true', help='only build from cached takes')
    ap.add_argument('--more', default='', help='comma-separated lines to give TAKES more takes (keeping theirs)')
    ap.add_argument('--only', default='', help='take (unless --build) and build these lines and no others; a trailing * is a prefix')
    a = ap.parse_args()
    meta = json.load(open(meta_path(), encoding='utf-8')) if os.path.exists(meta_path()) else {}
    if a.only:
        only = [l for l in LINES if any(l == o or (o.endswith('*') and l.startswith(o[:-1])) for o in a.only.split(','))]
        return build(meta if a.build else generate(only, more=bool(a.more)), set(only))
    if not a.build:
        redo = {s for s in a.redo.split(',') if s}
        built = built_lines()
        todo = [l for l in LINES
                if l in redo or (l not in meta and l not in built)
                or (l in meta and (any(meta[l].get(k) != v for k, v in signature(l).items())
                                   or not all(os.path.exists(take_path(l, k)) for k in range(len(meta[l]['takes'])))))]
        if todo:
            meta = generate(todo)
        if a.more:
            meta = generate([s for s in a.more.split(',') if s], more=True)
    build(meta)


def cut_go():
    """`death_go`: the GO out of `go` ("What are you WAITING for?! GO!!!"), as it was said (2026-12-25, the user: "reuse the GO line we already have")."""
    path = os.path.join(ASSETS, 'voice/boss2.json')
    y, sr = soundfile.read(os.path.join(ASSETS, 'sounds/voice/boss2/go.ogg'))
    y = y if y.ndim == 1 else y.mean(1)
    at = 2.50
    y = y[int(at * sr):].copy()
    n = int(.01 * sr)
    y[:n] *= np.linspace(0, 1, n)
    soundfile.write(os.path.join(ASSETS, 'sounds/voice/boss2/death_go.ogg'), y, sr, format='OGG', subtype='VORBIS')
    data = json.load(open(path))
    env, pitch, acc = tracks(y, sr)
    mouth = [[round(max(0, t - at), 2), m] for t, m in data['lines']['go']['mouth'] if t > at]
    data['lines']['death_go'] = {'len': round(len(y) / sr, 3), 'mood': 'shout', 'mouth': [[0.0, 'B']] + mouth, 'env': [round(float(v), 3) for v in env], 'pitch': [round(float(v), 2) for v in pitch], 'accent': [round(float(v), 3) for v in acc]}
    with open(path, 'w', newline='\n') as f:
        json.dump(data, f, separators=(',', ':'))
    sounds = read_sounds()
    sounds['voice.boss2.death_go'] = {'sounds': [{'name': 'papon:voice/boss2/death_go'}]}
    write_sounds(sounds)
    lp = os.path.join(ASSETS, 'lang/en_us.json')
    s = open(lp, encoding='utf-8').read()
    if '"speech.papon.boss2.death_go"' not in s:
        k = s.index('  "speech.papon.boss2.death_notyet"')
        open(lp, 'w', encoding='utf-8', newline='\n').write(s[:k] + '  "speech.papon.boss2.death_go": "GO!!!",\n' + s[k:])


def rebeat():
    """Only the cutscene's beats again, from the lines already in voice/boss2.json (no recording)."""
    path = os.path.join(ASSETS, 'voice/boss2.json')
    data = json.load(open(path))
    data['beats'] = beats(lengths(data))
    with open(path, 'w', newline='\n') as f:
        json.dump(data, f, separators=(',', ':'))
    print('beats:', json.dumps(data['beats']))


if __name__ == '__main__':
    if '--hold' in sys.argv:
        hold()
        rebeat()
    elif '--beats' in sys.argv:
        rebeat()
    elif '--cutgo' in sys.argv:
        cut_go()
        rebeat()
    else:
        main()
