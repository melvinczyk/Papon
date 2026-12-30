"""Talk to Papon: a local Ollama model plays him (tools/papon_persona.txt), his cloned voice says it (tools/voice_local.py). All of it on
this computer.

  py -3.13 tools/papon_chat.py                                      type to him; an empty line or Ctrl+C ends it
  py -3.13 tools/papon_chat.py --say "Hello how are you" "Are you bald?"      these lines, one after another, then the end
  --model NAME   another Ollama model       --persona FILE --voice x.wav --words "..." --name Bob    another NPC
  --mute         no sound (the times are still measured)

Both run on the graphics card (the voice gives back what it no longer needs: voice_local.slim), and every sentence is spoken as soon as it is written, while the next
is still being thought of. He starts to talk after the model's first sentence plus about half a second of voice.
"""
import argparse
import json
import os
import queue
import re
import subprocess
import sys
import threading
import time
import urllib.error
import urllib.request

import numpy as np

import voice_local
import voice_npc

HOST = 'http://127.0.0.1:11434'
MODEL, FROM = 'papon-mind', 'qwen3.5:4b'                            # the first is made of the second (mind_only)
REMEMBERS = 12                                                     # lines of the talk he is reminded of
LONGEST, SENTENCES = 80, 3                                                       # tokens and pieces of one answer


def ask(path, body, timeout=120):
    r = urllib.request.Request(HOST + path, json.dumps(body).encode(), {'Content-Type': 'application/json'})
    return urllib.request.urlopen(r, timeout=timeout)


def awake():
    try:
        return urllib.request.urlopen(HOST + '/api/version', timeout=2).status == 200
    except OSError:
        return False


def wake():
    """Ollama answering, started if it is not (its `list` starts the app). It may update itself first."""
    if awake():
        return
    try:
        subprocess.run(['ollama', 'list'], capture_output=True, timeout=30)
    except FileNotFoundError:
        sys.exit('Ollama is not installed: https://ollama.com')
    except subprocess.TimeoutExpired:
        pass
    for _ in range(30):
        if awake():
            return
        time.sleep(1)
    sys.exit('Ollama does not answer (it may be updating itself): open it, then try again')


def mind_only():
    """MODEL: FROM without the part that looks at pictures (0.9 GB of an 8 GB card, never used here). The same files on the disk, no
    download; `ollama rm papon-mind` takes it away."""
    with urllib.request.urlopen(HOST + '/api/tags', timeout=10) as r:
        have = {m['name'].removesuffix(':latest') for m in json.load(r)['models']}
    if MODEL in have:
        return
    if FROM not in have:
        sys.exit('He needs %s: ollama pull %s (3.3 GB), or --model with one you have (%s)' % (FROM, FROM, ', '.join(sorted(have))))
    whole = subprocess.run(['ollama', 'show', FROM, '--modelfile'], capture_output=True, encoding='utf-8', check=True).stdout.splitlines()
    froms = [i for i, line in enumerate(whole) if line.startswith('FROM ')]
    path = os.path.join(voice_local.ROOT, 'build/voice/papon-mind.modelfile')
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, 'w', encoding='utf-8') as f:
        f.write('\n'.join(line for i, line in enumerate(whole) if i not in froms[1:] and not line.startswith('#')))
    subprocess.run(['ollama', 'create', MODEL, '-f', path], capture_output=True, check=True)


def spoken(text):
    """Only what a mouth can say: no stage directions, marks or pictures; short shouts in small letters (the voice spells them)."""
    text = re.sub(r'\*[^*]*\*|\([^)]*\)|\[[^\]]*\]', ' ', text)
    text = text.replace('’', "'").replace('…', '...')
    text = re.sub(r'\s*[—–]\s*', ', ', text)
    text = re.sub(r'[^\w\s.,!?¡¿\'%-]', ' ', text)
    text = re.sub(r'\bAI\b', 'A.I.', text)
    text = re.sub(r'\b[A-Z]{2,3}\b', lambda m: m[0].capitalize(), text)
    return re.sub(r'\s+', ' ', text).strip()


def cut(text, first):
    """(a piece ready to be said, what is left) or (None, text). Very short sentences go with the next one."""
    for m in re.finditer(r'[.!?]+["\')]*\s+', text):
        if len(text[:m.end()].strip()) >= (8 if first else 25):
            return text[:m.end()], text[m.end():]
    return None, text


class Mind:
    """Who he is and what has been said."""

    def __init__(self, model, persona, name):
        self.model, self.name, self.said = model, name, []
        self.system = {'role': 'system', 'content': persona}
        self.options = {'num_gpu': 99, 'num_ctx': 2048, 'num_predict': LONGEST, 'temperature': 0.7, 'repeat_penalty': 1.0, 'presence_penalty': 0.0,
                        'stop': ['\nPlayer:', '\n%s:' % name]}

    def chat(self, messages, **more):
        body = {'model': self.model, 'messages': messages, 'stream': True, 'think': False, 'keep_alive': '10m',
                'options': dict(self.options, **more)}
        try:
            with ask('/api/chat', body) as r:
                for line in r:
                    d = json.loads(line)
                    if d.get('error'):
                        raise RuntimeError(d['error'])
                    yield d.get('message', {}).get('content', '')
        except urllib.error.HTTPError as e:
            raise RuntimeError('Ollama: ' + e.read().decode(errors='replace')) from None

    def load(self):
        for _ in self.chat([self.system, {'role': 'user', 'content': 'Hello'}], num_predict=1):       # his character is read once, kept
            pass

    def where(self):
        """How much of the model is on the graphics card, 0 to 1."""
        with urllib.request.urlopen(HOST + '/api/ps', timeout=5) as r:
            for m in json.load(r)['models']:
                if m['name'].removesuffix(':latest') == self.model.removesuffix(':latest'):
                    return m['size_vram'] / m['size']
        return 0

    def answer(self, line):
        """The answer in pieces ready to be spoken, as they are written."""
        self.said.append({'role': 'user', 'content': line})
        whole, rest, first, n = '', '', True, 0
        for bit in self.chat([self.system] + self.said[-REMEMBERS:]):
            whole, rest = whole + bit, rest + bit
            piece, rest = cut(rest, first)
            if piece and spoken(piece):
                first, n = False, n + 1
                yield spoken(piece)
                if n == SENTENCES:                                 # enough: the player's turn
                    whole, rest = whole[:len(whole) - len(rest)], ''
                    break
        # an answer that ran out of room ends in the middle of a sentence: that piece is left unsaid, unless it is all there is
        if spoken(rest) and (first or re.search(r'[.!?]["\')]*\s*$', rest)):
            yield spoken(rest)
        self.said.append({'role': 'assistant', 'content': whole.strip()})

    def forget(self):
        try:
            ask('/api/generate', {'model': self.model, 'keep_alive': 0}, 10).read()
        except OSError:
            pass


def rehearse(mind, tts, prompt, most=6):
    """Both at work, unheard, until the voice is quicker than speech twice running: the model's loading pushed it out of the card's
    memory, and Windows brings it back only as it is used."""
    good = 0
    for _ in range(most):
        for _ in mind.chat([mind.system, {'role': 'user', 'content': 'Hello'}], num_predict=12):
            pass
        sound, t = [], time.perf_counter()
        voice_local.stream(tts, prompt, 'Welcome, my friend, come in.', lambda wav, rate: sound.append(len(wav) / rate))
        good = good + 1 if time.perf_counter() - t < sum(sound) else 0
        if good == 2:
            return


def reply(mind, tts, prompt, line, speaker=None, seed=7):
    """He thinks in one thread and talks in this one. Returns what he said and what the player noticed."""
    pieces, asked, seen, sound = queue.Queue(), time.perf_counter(), {'pauses': [], 'breaks': []}, []

    def think():
        try:
            for p in mind.answer(line):
                seen.setdefault('sentence', time.perf_counter() - asked)
                pieces.put(p)
            pieces.put(None)
        except Exception as e:
            pieces.put(e)

    threading.Thread(target=think, daemon=True).start()
    ends, words = None, []

    def play(wav, rate, begins):
        nonlocal ends
        if speaker:
            speaker.play(wav)
        now = time.perf_counter()
        if ends is None:
            seen['voice'], ends = now - asked, now
        elif now > ends:
            seen['pauses' if begins else 'breaks'].append(now - ends)
            ends = now
        ends += len(wav) / rate
        sound.append(wav)

    print('%s:' % mind.name, end='', flush=True)
    while (p := pieces.get()) is not None:
        if isinstance(p, Exception):
            raise p
        print(' ' + p, end='', flush=True)
        words.append(p)
        voice_npc.say_aloud(tts, prompt, p, play, seed)
    print(flush=True)
    seen['long'] = sum(map(len, sound)) / 24000
    if speaker:
        speaker.wait()
    return ' '.join(words), np.concatenate(sound) if sound else np.zeros(0, np.float32), seen


def main():
    import soundfile
    ap = argparse.ArgumentParser()
    ap.add_argument('--say', nargs='+')
    ap.add_argument('--model', default=MODEL)
    ap.add_argument('--persona', default=os.path.join(voice_local.ROOT, 'tools/papon_persona.txt'))
    ap.add_argument('--name', default='Papon')
    ap.add_argument('--voice')
    ap.add_argument('--words')
    ap.add_argument('--mute', action='store_true')
    ap.add_argument('--times', action='store_true', help='show how long everything took')
    ap.add_argument('--out', default=os.path.join(voice_local.ROOT, 'build/voice/chat'))
    a = ap.parse_args()
    if bool(a.voice) != bool(a.words):
        ap.error('--voice and --words go together')
    print('(waking %s up, about half a minute...)' % a.name, flush=True)
    wake()
    if a.model == MODEL:
        mind_only()
    mind = Mind(a.model, open(a.persona, encoding='utf-8').read(), a.name)
    mind.forget()                                                  # one left over from a talk cut short
    tts, prompt = voice_npc.ready(a.voice, a.words, slim=True)
    voice_local.torch.cuda.empty_cache()
    try:
        mind.load()                                                # after the voice, into the room it left
        there = mind.where()
        rehearse(mind, tts, prompt)
    except (OSError, RuntimeError) as e:
        sys.exit('%s cannot think: %s' % (a.name, e))
    if there < 0.99:
        print('(only %d%% of %s fits on the graphics card: his answers will be slow. Close other programs, or --model gemma3:1b)' % (100 * there, a.model))
    os.makedirs(a.out, exist_ok=True)
    speaker = None if a.mute else voice_npc.Speaker(24000)
    lines = iter(a.say) if a.say else iter(lambda: input('\nYou: ').strip(), '')
    try:
        for i, line in enumerate(lines):
            if a.say:
                print('\nYou: ' + line, flush=True)
            _, wav, s = reply(mind, tts, prompt, line, speaker, 7 + i)
            soundfile.write('%s/%02d.wav' % (a.out, i), wav, 24000)
            if a.times or a.say:
                print('  [first sentence written %.2f s, talking after %.2f s | %.1f s long | waits between sentences %s | breaks inside one %s]' % (
                    s.get('sentence', 0), s.get('voice', 0), s['long'], ' '.join('%.2f' % x for x in s['pauses']) or 'none',
                    ' '.join('%.2f' % x for x in s['breaks']) or 'none'), flush=True)
    except (KeyboardInterrupt, EOFError):
        print()
    finally:
        if speaker:
            speaker.close()
        mind.forget()


if __name__ == '__main__':
    sys.exit(main())
