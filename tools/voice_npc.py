"""An NPC that answers out loud, as if in a game: the player says a line, the NPC's cloned voice starts at once and goes on while the
rest of it is still being made (tools/voice_local.py stream). Windows, an NVIDIA card, nothing but what voice_local.py needs.

  py -3.13 tools/voice_npc.py
  py -3.13 tools/voice_npc.py --player "Any tacos left?" --reply "For you, my friend, always."
  py -3.13 tools/voice_npc.py --voice npc.wav --words "What is said in npc.wav" --name Bob        another NPC (5 to 10 s of clean speech)

The reply is given, not thought up: a game would add the time its writer (a language model) takes to its first sentence. The model is
loaded once, before the player speaks, as a game would do at its loading screen.
"""
import argparse
import ctypes
import os
import sys
import time

import numpy as np

import voice_local

HELLO, ANSWER = 'Hello how are you', 'I am doing good, but the weather is looking bad'


class Speaker:
    """The computer's own sound output (winmm), a piece queued behind the last."""

    class Format(ctypes.Structure):
        _pack_ = 1
        _fields_ = [('tag', ctypes.c_ushort), ('channels', ctypes.c_ushort), ('rate', ctypes.c_uint), ('bytes', ctypes.c_uint),
                    ('align', ctypes.c_ushort), ('bits', ctypes.c_ushort), ('extra', ctypes.c_ushort)]

    class Header(ctypes.Structure):
        _fields_ = [('data', ctypes.c_void_p), ('length', ctypes.c_uint), ('recorded', ctypes.c_uint), ('user', ctypes.c_void_p),
                    ('flags', ctypes.c_uint), ('loops', ctypes.c_uint), ('next', ctypes.c_void_p), ('reserved', ctypes.c_void_p)]

    def __init__(self, rate):
        self.mm, self.handle, self.queued = ctypes.WinDLL('winmm'), ctypes.c_void_p(), []
        f = self.Format(1, 1, rate, rate * 2, 2, 16, 0)
        self.ask(self.mm.waveOutOpen(ctypes.byref(self.handle), ctypes.c_uint(0xFFFFFFFF), ctypes.byref(f), None, None, 0))

    @staticmethod
    def ask(error):
        if error:
            raise OSError('no sound output (winmm error %d): try --mute' % error)

    def play(self, wav):
        data = (np.clip(wav, -1, 1) * 32767).astype('<i2').tobytes()
        buf = ctypes.create_string_buffer(data, len(data))
        h = self.Header(ctypes.cast(buf, ctypes.c_void_p), len(data))
        self.ask(self.mm.waveOutPrepareHeader(self.handle, ctypes.byref(h), ctypes.sizeof(h)))
        self.ask(self.mm.waveOutWrite(self.handle, ctypes.byref(h), ctypes.sizeof(h)))
        self.queued.append((h, buf))

    def wait(self):
        while any(not h.flags & 1 for h, _ in self.queued):        # WHDR_DONE
            time.sleep(0.02)

    def close(self):
        self.wait()
        for h, _ in self.queued:
            self.mm.waveOutUnprepareHeader(self.handle, ctypes.byref(h), ctypes.sizeof(h))
        self.mm.waveOutClose(self.handle)


QUIET, AHEAD = 0.02, 0.24                                          # what counts as a word; seconds of it in hand before he starts


def say_aloud(tts, prompt, text, out, seed=7):
    """The line while it is made: out(sound, rate, begins), begins only for its first piece. The breath of silence the model likes to
    open with is left out."""
    held, begun = [np.zeros(0, np.float32)], []

    def go(wav, rate):
        out(wav, rate, not begun)
        begun.append(1)

    def play(wav, rate):
        if begun:
            return go(wav, rate)
        wav = np.concatenate((held[0], wav))
        loud = np.abs(wav) > QUIET
        held[0] = wav[max(0, int(np.argmax(loud)) - rate // 50):] if loud.any() else wav[:0]
        if len(held[0]) >= AHEAD * rate:
            go(held[0], rate)

    voice_local.stream(tts, prompt, text, play, seed=seed)
    if not begun and len(held[0]):
        go(held[0], 24000)


def answer(tts, prompt, text, mute=False, seed=7):
    """Says it; returns the sound and what the player noticed: seconds to the first word, silent gaps."""
    pieces, seen, speaker = [], {'gaps': [], 'spare': []}, None if mute else Speaker(24000)
    asked = time.perf_counter()

    def out(wav, rate, _):
        if speaker:
            speaker.play(wav)
        now = time.perf_counter()
        if not pieces:
            seen['word'] = now - asked
        else:
            seen['spare'].append(seen['ends'] - now)               # how much was left to play when this came
            if now > seen['ends']:
                seen['gaps'].append(now - seen['ends'])
        seen['ends'] = max(now, seen.get('ends', 0)) + len(wav) / rate
        pieces.append(wav)

    say_aloud(tts, prompt, text, out, seed)
    seen['made'] = time.perf_counter() - asked
    if speaker:
        speaker.close()
    return np.concatenate(pieces), seen


def ready(voice=None, words=None, size='1.7B', slim=False):
    """The model and the voice, with everything the card does the first time already done."""
    import soundfile
    tts = voice_local.load(size)
    if voice:
        y, sr = soundfile.read(voice, dtype='float32')
        prompt = tts.create_voice_clone_prompt(ref_audio=(y.mean(1) if y.ndim > 1 else y, sr), ref_text=words)
    else:
        prompt = voice_local.papon(tts)
    if slim:
        voice_local.slim(tts)
    for _ in range(2):
        voice_local.stream(tts, prompt, 'Hello there, my friend. Come in, sit down, the tacos are ready.', lambda wav, rate: None)
    return tts, prompt


def main():
    import soundfile
    ap = argparse.ArgumentParser()
    ap.add_argument('--player', default=HELLO)
    ap.add_argument('--reply', default=ANSWER)
    ap.add_argument('--name', default='Papon')
    ap.add_argument('--voice', help='a recording to clone (default: Papon)')
    ap.add_argument('--words', help='what is said in it')
    ap.add_argument('--size', default='1.7B', choices=['1.7B', '0.6B'])
    ap.add_argument('--times', type=int, default=1, help='ask again, another take each time')
    ap.add_argument('--mute', action='store_true')
    ap.add_argument('--out', default=os.path.join(voice_local.ROOT, 'build/voice/npc.wav'))
    a = ap.parse_args()
    if bool(a.voice) != bool(a.words):
        ap.error('--voice and --words go together')
    print('(loading the game...)', flush=True)
    tts, prompt = ready(a.voice, a.words, a.size)
    os.makedirs(os.path.dirname(os.path.abspath(a.out)), exist_ok=True)
    for i in range(a.times):
        print('\nPlayer: %s\n%s: %s' % (a.player, a.name, a.reply), flush=True)
        wav, s = answer(tts, prompt, a.reply, a.mute, 7 + i)
        soundfile.write(a.out if i == 0 else '%s_%d%s' % (os.path.splitext(a.out)[0], i, os.path.splitext(a.out)[1]), wav, 24000)
        print('  [starts talking after %.2f s | %.1f s long, made in %.1f s | %s]' % (
            s['word'], len(wav) / 24000, s['made'],
            'no gaps, never less than %.2f s in hand' % min(s['spare'], default=0) if not s['gaps'] else '%d gaps, longest %.2f s' % (len(s['gaps']), max(s['gaps']))), flush=True)


if __name__ == '__main__':
    sys.exit(main())
