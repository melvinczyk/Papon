"""The credits' pictures and their song (docs/FIGHT_CUTSCENES_HANDOFF.md, "The credits").

  python3.11 tools/gen_credits.py [pictures] [song]     (default: both)

pictures: tools/src/credits/*.png (the user's screenshots, gitignored, named by date) -> textures/gui/credits/01.jpg.. (dates and sizes in credits.json) oldest
          first but for LAST, 1280 wide at most, JPEG: about 4 MB for all twenty instead of 27 (the game's reader, stb, takes JPEG).
          Also the pack's logo, tools/src/credits/groid_pack_title.gif (the instance's config/fancymenu/assets) -> logo.png, its frames
          one under another ("logo" in credits.json: a frame's size, how many, ms each).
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
LAST = '2026-10-29_00.55.06.png'        # the four round the end portal: the last picture, alone on the screen
LOGO = 804                              # px, a frame's width
CUT, END, FADE = 90.33, 164.5, 7.6      # s of the record: a verse is over at 156.7, and the band alone goes on under the last picture, out as it goes (Credits.END is 1484 ticks)


def smooth(p):       # (drawn smaller than it is)
    with open(p + '.mcmeta', 'w') as m:
        m.write('{"texture":{"blur":true,"clamp":true}}\n')


def logo(out):
    import numpy as np
    from PIL import Image, ImageSequence
    gif = Image.open(os.path.join(ROOT, 'tools', 'src', 'credits', 'groid_pack_title.gif'))
    ms = gif.info['duration']
    frames = [f.convert('RGBA') for f in ImageSequence.Iterator(gif)]
    boxes = [f.getbbox() for f in frames]
    # (the empty margins off, but for a little: smoothed, one frame must not show at the edge of the next)
    box = [min(b[0] for b in boxes) - 4, min(b[1] for b in boxes) - 4, max(b[2] for b in boxes) + 4, max(b[3] for b in boxes) + 4]
    w, h = LOGO, round((box[3] - box[1]) * LOGO / (box[2] - box[0]))
    strip = Image.new('RGBA', (w, h * len(frames)))
    for i, f in enumerate(frames):
        strip.paste(f.crop(box).resize((w, h), Image.LANCZOS), (0, i * h))
    # (colours to the nearest 8: not seen, and half the file)
    n = np.array(strip).astype(int)
    n[..., :3] = np.minimum(255, (n[..., :3] + 4) // 8 * 8)
    n[n[..., 3] == 0] = 0
    strip = Image.fromarray(n.astype('uint8'))
    p = os.path.join(out, 'logo.png')
    strip.save(p, optimize=True)
    smooth(p)
    print('logo', strip.size, os.path.getsize(p) // 1024, 'KB')
    return {'file': 'logo', 'w': w, 'h': h, 'frames': len(frames), 'ms': ms}


def pictures():
    from PIL import Image
    out = os.path.join(ASSETS, 'textures', 'gui', 'credits')
    os.makedirs(out, exist_ok=True)
    index = []
    for i, f in enumerate(sorted(glob.glob(os.path.join(ROOT, 'tools', 'src', 'credits', '*.png')), key=lambda f: (os.path.basename(f) == LAST, f)), 1):
        im = Image.open(f).convert('RGB')
        full = im.size
        if im.width > WIDTH:
            im = im.resize((WIDTH, round(im.height * WIDTH / im.width)), Image.LANCZOS)
        p = os.path.join(out, f'{i:02d}.jpg')
        im.save(p, quality=QUALITY, optimize=True, progressive=False)
        smooth(p)
        index.append({'date': os.path.basename(f)[:10], 'w': im.width, 'h': im.height})
        print(f'{i:02d}', os.path.basename(f), full, '->', im.size, os.path.getsize(p) // 1024, 'KB')
    with open(os.path.join(ASSETS, 'credits.json'), 'w') as f:
        f.write(json.dumps({'logo': logo(out), 'pictures': index}, separators=(',', ':')) + '\n')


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
