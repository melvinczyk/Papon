"""The credits' pictures and their song (docs/FIGHT_CUTSCENES_HANDOFF.md, "The credits").

  python3.11 tools/gen_credits.py [pictures] [song]     (default: both)

pictures: tools/src/credits/*.png (the user's screenshots, gitignored, named by date) -> textures/gui/credits/01.jpg.. (dates and sizes in credits.json) oldest
          first, 1280 wide at most, JPEG: about 4 MB for all twenty instead of 27 (the game's reader, stb, takes JPEG).
song:     tools/src/song/amor_eterno.mp3 -> sounds/music/amor_eterno/{a,b}.ogg, one recording cut at CUT (on a beat): a from its first
          note under his death, b under the credits, faded out after a finished verse. Then tools/master_music.py amor_eterno.
"""
import glob
import json
import os
import sys

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..')
ASSETS = os.path.join(ROOT, 'src', 'main', 'resources', 'assets', 'papon')
WIDTH, QUALITY = 1280, 86
CUT, END, FADE = 90.33, 210.5, 2.6      # s of the record (the last word used ends at 207.6)


def pictures():
    from PIL import Image
    out = os.path.join(ASSETS, 'textures', 'gui', 'credits')
    os.makedirs(out, exist_ok=True)
    index = []
    for i, f in enumerate(sorted(glob.glob(os.path.join(ROOT, 'tools', 'src', 'credits', '*.png'))), 1):
        im = Image.open(f).convert('RGB')
        full = im.size
        if im.width > WIDTH:
            im = im.resize((WIDTH, round(im.height * WIDTH / im.width)), Image.LANCZOS)
        p = os.path.join(out, f'{i:02d}.jpg')
        im.save(p, quality=QUALITY, optimize=True, progressive=False)
        with open(p + '.mcmeta', 'w') as m:       # (drawn smaller than it is: smoothed)
            m.write('{"texture":{"blur":true,"clamp":true}}\n')
        index.append({'date': os.path.basename(f)[:10], 'w': im.width, 'h': im.height})
        print(f'{i:02d}', os.path.basename(f), full, '->', im.size, os.path.getsize(p) // 1024, 'KB')
    with open(os.path.join(ASSETS, 'credits.json'), 'w') as f:
        f.write(json.dumps({'pictures': index}, separators=(',', ':')) + '\n')


def song():
    import librosa
    import numpy as np
    import soundfile as sf
    y, sr = librosa.load(os.path.join(ROOT, 'tools', 'src', 'song', 'amor_eterno.mp3'), sr=44100, mono=False)
    y = np.atleast_2d(y).T
    out = os.path.join(ASSETS, 'sounds', 'music', 'amor_eterno')
    os.makedirs(out, exist_ok=True)
    for name, a, b in (('a', 0.0, CUT), ('b', CUT, END)):
        x = y[int(a * sr):int(b * sr)].copy()
        if name == 'b':
            n = int(FADE * sr)
            x[-n:] *= (np.cos(np.linspace(0, np.pi, n)) * 0.5 + 0.5)[:, None]
        with sf.SoundFile(os.path.join(out, name + '.ogg'), 'w', sr, x.shape[1], format='OGG', subtype='VORBIS') as f:
            for i in range(0, len(x), 65536):       # (one big write overflows libsndfile's stack on Windows)
                f.write(x[i:i + 65536])
        print(name, round(len(x) / sr, 2), 's')


if __name__ == '__main__':
    what = sys.argv[1:] or ['pictures', 'song']
    if 'pictures' in what:
        pictures()
    if 'song' in what:
        song()
