#!/usr/bin/env python3
"""The credits after his death (credits/Credits, credits/client/CreditsScript) and "3 Days Later", up to where the finale's picture would come up, drawn without
the game: a frame a tick, laid out as the game does (units of a 240 high screen, its own font), with their song.

  python3.11 tools/credits_clip.py                                  build/fight/credits.mp4, in the format of tools/fight_long.sh's clips
  python3.11 tools/credits_clip.py --still 80,250,2390 out.jpg      those ticks on one sheet (2400 on: the finale's own clock, its card at 2430 to 2500)
  python3.11 tools/credits_clip.py --join build/fight/death_long_sound.mp4 out.mp4      his death, then credits.mp4: the song's second part laid on the very
                                                                                        sample its first ends on (the death's last picture is up to a tick later)

The clocks, the four, the pictures and the words are read from the mod; the layout is CreditsScript's: change both. The four's numbers come from
build/fight/credits_stats.json (never in the repository): {"players": {name: {ticks, deaths, killer, mobs, bosses, damage, cm}}}, a line left out where one is
missing, as the game leaves out a killer or a ledger it does not have."""
import datetime
import functools
import json
import multiprocessing as mp
import os
import re
import subprocess
import sys
import wave
import zipfile

import cv2
import numpy as np
from PIL import Image

import finale_animatic as F

ROOT, ART = F.ROOT, os.path.join(F.ASSETS, 'textures/gui/credits')
OUT, STATS = os.path.join(ROOT, 'build/fight/credits.mp4'), os.path.join(ROOT, 'build/fight/credits_stats.json')
W, H, SS, FPS = 960, 540, 2, 20                   # (drawn twice as big, 1920 x 1080, where the font's pixels are the game's; then made smaller)
S = H * SS / 240
WIDE = W * SS / S
WHITE, GREY, GOLD = (255, 255, 255), (0x9A, 0x9A, 0x9A), (0xF2, 0xB6, 0x32)
JAVA = os.path.join(ROOT, 'src/main/java/com/groid/papon')


def ints(path):
    return {k: int(v) for k, v in re.findall(r'\b([A-Z][A-Z_]*) = (\d+)\b', open(os.path.join(JAVA, path), encoding='utf-8').read())}


C, D = ints('credits/Credits.java'), ints('finale/Ofrenda.java')
PLAYERS = [n for n, _ in re.findall(r'\{"(\w+)", "([0-9a-f-]{36})"\}', open(os.path.join(JAVA, 'credits/Credits.java')).read())]
DATA = json.load(open(os.path.join(F.ASSETS, 'credits.json')))
PICS = DATA['pictures']
LANG = json.load(open(os.path.join(F.ASSETS, 'lang/en_us.json'), encoding='utf-8'))
END, TOTAL = C['END'], C['END'] + D['CRICKETS']   # (the finale's first sound of its own: nothing of it from there on)


def tr(key): return LANG['cine.papon.credits.' + key]


def at(i): return C['PICTURES'] + i * C['EACH']


def clamp(x, a=0.0, b=1.0): return min(b, max(a, x))


def ramp(t, a, b):
    k = clamp((t - a) / max(1e-4, b - a))
    return k * k * (3 - 2 * k)


def window(t, a, b, ease): return ramp(t, a, a + ease) * (1 - ramp(t, b - ease, b))


# ---------------------------------------------------------------- the game's font

@functools.lru_cache(None)
def sheets():
    """Every letter: (its sheet, x, y, w, h, how far up it starts, how far on the next one is), the first provider that has it."""
    out, jar = {' ': (None, 0, 0, 0, 0, 0, 4)}, zipfile.ZipFile(next(p for p in F.MC_JARS if p and os.path.exists(p)))
    for p in json.loads(jar.read('assets/minecraft/font/include/default.json'))['providers']:
        if p['type'] != 'bitmap':
            continue
        with jar.open('assets/minecraft/textures/' + p['file'].split(':')[1]) as f:
            img = np.array(Image.open(f).convert('RGBA'))[..., 3]
        rows = [list(r) for r in p['chars']]
        w, h = img.shape[1] // len(rows[0]), img.shape[0] // len(rows)
        for j, r in enumerate(rows):
            for i, c in enumerate(r):
                if c == '\0' or c in out:
                    continue
                on = np.nonzero(img[j * h:j * h + h, i * w:i * w + w].any(0))[0]
                scale = p.get('height', 8) / h
                out[c] = (img, i * w, j * h, w, h, p['ascent'], int(0.5 + (on[-1] + 1 if len(on) else 0) * scale) + 1)
    return out


@functools.lru_cache(4096)
def letters(s):
    """The words as the font's own pixels (3 rows over the line's top, for the accents) and how wide the game says they are."""
    g = [sheets()[c] for c in s]
    width = sum(q[6] for q in g)
    m, x = np.zeros((16, width + 9), np.uint8), 0
    for img, u, v, w, h, up, on in g:
        if img is not None:
            y = 3 + 7 - up
            m[y:y + h, x:x + w] = np.maximum(m[y:y + h, x:x + w], img[v:v + h, u:u + w])
        x += on
    return m, width


def over(img, x0, y0, colour, alpha):
    """A colour (or a picture) over the frame, its own opacity 0..255 per pixel, or one number for all of it."""
    h, w = alpha.shape[:2]
    a = (alpha.astype(np.float32) / 255)[..., None]
    roi = img[y0:y0 + h, x0:x0 + w]
    roi[:] = np.rint(roi * (1 - a) + np.asarray(colour, np.float32) * a).astype(np.uint8)


def nearest(img, art, x, y, size, k, colour=None):
    """Pixels as pixels: {@code art} (a mask with a colour, or RGBA) at x, y of the screen in real pixels, each {@code size} of them."""
    h, w = art.shape[:2]
    x0, x1 = max(0, int(np.ceil(x - 0.5))), min(img.shape[1], int(np.ceil(x + w * size - 0.5)))
    y0, y1 = max(0, int(np.ceil(y - 0.5))), min(img.shape[0], int(np.ceil(y + h * size - 0.5)))
    if x1 <= x0 or y1 <= y0:
        return
    u = np.clip(((np.arange(x0, x1) + 0.5 - x) / size).astype(int), 0, w - 1)
    v = np.clip(((np.arange(y0, y1) + 0.5 - y) / size).astype(int), 0, h - 1)
    p = art[v[:, None], u[None]]
    over(img, x0, y0, colour if colour else p[..., :3], (p if colour else p[..., 3]) * k)


def text(img, s, x, y, size, colour, k, room, align):
    a = int(clamp(k) * 255)
    if a < 5:
        return
    m, width = letters(s)
    z = min(size, room / max(1, width))
    nearest(img, m, (x - width * z * align) * S, (y + (size - z) * 4 - 3 * z) * S, z * S, a / 255, colour)


# ---------------------------------------------------------------- the credits

def smooth(img, art, x, y, w, h, k, near=0.0):
    """A picture (smoothed: its mcmeta says blur) in that box of the screen, {@code near} of each side cropped."""
    x, y, w, h = x * S, y * S, w * S, h * S
    x0, x1, y0, y1 = (int(np.ceil(q - 0.5)) for q in (x, x + w, y, y + h))
    if k <= 0.004 or x1 <= x0 or y1 <= y0:
        return
    ah, aw = art.shape[:2]
    kx, ky = aw * (1 - 2 * near) / w, ah * (1 - 2 * near) / h
    m = np.array([[kx, 0, (x0 + 0.5 - x) * kx + near * aw - 0.5], [0, ky, (y0 + 0.5 - y) * ky + near * ah - 0.5]], np.float64)
    p = cv2.warpAffine(art, m, (x1 - x0, y1 - y0), flags=cv2.INTER_LINEAR | cv2.WARP_INVERSE_MAP, borderMode=cv2.BORDER_REPLICATE)
    roi = img[y0:y1, x0:x1]
    if art.shape[2] == 4:
        over(img, x0, y0, p[..., :3], p[..., 3] * k)
    else:
        cv2.addWeighted(p, k, roi, 1 - k, 0, dst=roi)


@functools.lru_cache(3)
def photo(i): return np.array(Image.open(os.path.join(ART, '%02d.jpg' % (i + 1))).convert('RGB'))


@functools.lru_cache(1)
def logo(): return np.array(Image.open(os.path.join(ART, DATA['logo']['file'] + '.png')).convert('RGBA'))


@functools.lru_cache(4)
def face(name):
    skin = np.array(Image.open(os.path.join(ART, name.lower() + '.png')).convert('RGBA'))
    return skin[8:16, 8:16], skin[8:16, 40:48]


def card(img, t, k):
    if k <= 0.004:
        return
    g = DATA['logo']
    w = min(288, WIDE * 0.8)
    h, f = w * g['h'] / g['w'], int(t * 50 / g['ms']) % g['frames']
    smooth(img, logo()[f * g['h']:(f + 1) * g['h']], (WIDE - w) / 2, 106 - h / 2, w, h, k)
    text(img, tr('created'), WIDE / 2, 170, 1.5, WHITE, k, WIDE * 0.9, 0.5)


def picture(img, i, cx, cy, bw, bh, along, k):
    if k <= 0.004:
        return
    p = PICS[i]
    fit = min(bw / p['w'], bh / p['h'])
    pw, ph = p['w'] * fit, p['h'] * fit
    y = cy - ph / 2
    smooth(img, photo(i), cx - pw / 2, y, pw, ph, k, 0.03 * clamp(along, 0, 1.2))
    d = datetime.date.fromisoformat(p['date'])
    text(img, d.strftime('%B ') + '%d, %d' % (d.day, d.year), cx, y + ph + 6, 0.75, GREY, k, bw, 0.5)


def count(n): return format(int(n + 0.5), ',d')


def played(ticks):
    m = int(ticks) // 1200
    return '%dm' % m if m < 60 else '%s %dm' % (format(m // 60, ',d') + 'h', m % 60)


@functools.lru_cache(1)
def stats():
    got = json.load(open(STATS))['players'] if os.path.exists(STATS) else {}
    lost = [n for n in PLAYERS if n not in got]
    if lost:
        print('! no numbers for ' + ', '.join(lost) + ': name and face only (' + STATS + ')')
    return got


def player(img, name, x, room, t, k):
    for layer in face(name):
        nearest(img, layer, x * S, 24 * S, 3 * S, k)
    text(img, name, x + 30, 32, 1, GOLD, k, room - 30, 0)
    p = stats().get(name)
    if not p:
        return
    rows, up = [], [1 - (1 - clamp((t - 16 - i * 12) / 34)) ** 3 for i in range(8)]
    for key, field, show in (('time', 'ticks', played), ('deaths', 'deaths', count), ('killer', 'killer', None), ('mobs', 'mobs', count), ('bosses', 'bosses', count),
                             ('damage', 'damage', lambda n: tr('hearts').replace('%s', count(n / 20))), ('distance', 'cm', lambda n: format(n / 100000, ',.1f') + ' km')):
        if p.get(field) not in (None, ''):
            rows.append((tr(key), show(p[field] * up[len(rows)]) if show else p[field]))
    for i, (what, n) in enumerate(rows):
        a, y = k * ramp(t, 12 + i * 12, 26 + i * 12), 58 + i * 21
        text(img, what, x, y, 0.75, GREY, a, room, 0)
        text(img, n, x, y + 8, 1, WHITE, a, room, 0)


def songs(img, x, room, t, k):
    text(img, tr('songs'), x, 58, 1, GOLD, k, room, 0)
    for i in range(5):
        text(img, tr('song.%d' % i), x, 78 + i * 16, 1, WHITE, k * ramp(t, 12 + i * 12, 26 + i * 12), room, 0)


def days(img, t):
    """OfrendaScript.words, by the finale's clock: half as big again as the chat's, at the gui scale the game picks for 1920 x 1080 (4)."""
    k = ramp(t, D['CARD_IN'], D['CARD_IN'] + 18) * (1 - ramp(t, D['CARD_OUT'] - 18, D['CARD_OUT']))
    if k <= 0.02:
        return
    m, width = letters(LANG['cine.papon.finale.days_later'])
    gui = 4 * H * SS / 1080
    z = min(1.5, W * SS / gui * 0.9 / width) * gui
    nearest(img, m, W * SS / 2 - width // 2 * z, H * SS / 2 - (4 + 3) * z, z, max(4, int(k * 255)) / 255, WHITE)


def frame(t):
    img = np.zeros((H * SS, W * SS, 3), np.uint8)
    if t >= END:
        days(img, t - END)
        return cv2.resize(img, (W, H), interpolation=cv2.INTER_AREA)
    card(img, t, window(t, C['CARD'], C['CARD_END'], 24))
    last = len(PICS) - 1
    for i in range(len(PICS)):
        a, b = at(i), C['BLACK'] if i == last else at(i + 1)
        if not a <= t < b + C['CROSS']:
            continue
        if i == last:
            picture(img, i, WIDE / 2, 112, WIDE * 0.84, 178, (t - a) / (b - a), ramp(t, a, a + C['CROSS']) * (1 - ramp(t, C['LAST_OUT'], C['BLACK'])))
        else:
            picture(img, i, WIDE * 0.335, 114, WIDE * 0.57, 176, (t - a) / (b - a), window(t, a, b + C['CROSS'], C['CROSS']))
    x, room = WIDE * 0.66, WIDE * 0.295
    for i, name in enumerate(PLAYERS):
        a, b = at(i * C['PER_PLAYER']), at((i + 1) * C['PER_PLAYER'])
        if a <= t < b:
            player(img, name, x, room, t - a, window(t, a, b, 14))
    a, b = at(len(PLAYERS) * C['PER_PLAYER']), at(last)
    if a <= t < b:
        songs(img, x, room, t - a, window(t, a, b, 14))
    return cv2.resize(img, (W, H), interpolation=cv2.INTER_AREA)


def some(ts):
    cv2.setNumThreads(1)
    return b''.join(frame(t).tobytes() for t in ts)


# ---------------------------------------------------------------- the song

def pcm(part): return F.pcm(F.papon_event('music.amor_eterno.' + part))


def song():
    """The second part from the first tick, down as the scene ends (CreditsScript's ramp); as loud as tools/fight_sound.py leaves the first in the death's clip."""
    n = int(TOTAL / 20 * F.SR)
    y = np.zeros((n, 2), np.float32)
    b = pcm('b')[:n]
    y[:len(b)] = b
    k = clamp_all((np.arange(n) / F.SR * 20 - (END - 12)) / 10)
    return level(y * (1 - k * k * (3 - 2 * k))[:, None])


def clamp_all(x): return np.clip(x, 0, 1)


def level(y): return np.tanh(y * 1.2) * 32000 / 32768


def write(y, path):
    with wave.open(path, 'wb') as w:
        w.setnchannels(2)
        w.setsampwidth(2)
        w.setframerate(F.SR)
        w.writeframes(np.rint(np.clip(y, -1, 1) * 32767).astype('<i2').tobytes())


def ffmpeg(*a, **k): return subprocess.run(['ffmpeg', '-v', 'error', '-y', *a], check=True, **k)


def film():
    wav = OUT[:-4] + '.wav'
    y = song()
    write(y, wav)
    stats()
    enc = subprocess.Popen(['ffmpeg', '-v', 'error', '-y', '-f', 'rawvideo', '-pix_fmt', 'rgb24', '-s', '%dx%d' % (W, H), '-r', str(FPS), '-i', '-', '-i', wav,
                            '-c:v', 'libx264', '-pix_fmt', 'yuv420p', '-crf', '18', '-video_track_timescale', '10240', '-c:a', 'aac', '-b:a', '160k', '-shortest', OUT], stdin=subprocess.PIPE)
    with mp.Pool(4) as pool:
        for part in pool.imap(some, [range(a, min(TOTAL, a + 24)) for a in range(0, TOTAL, 24)]):
            enc.stdin.write(part)
    enc.stdin.close()
    if enc.wait():
        sys.exit('ffmpeg failed')
    os.remove(wav)
    print(OUT, '%.2f s, %d pictures, loudest %.2f' % (TOTAL / 20, TOTAL, np.abs(y).max()))


def extradata(f):
    return subprocess.run(['ffprobe', '-v', 'error', '-select_streams', 'v', '-show_data_hash', 'md5', '-show_entries', 'stream=extradata_hash', '-of', 'csv=p=0', f],
                          capture_output=True, text=True, check=True).stdout.strip()


def join(death, out):
    """One film of both. The song's first part is found in the death's sound (its last three seconds), and the second goes on from the sample after it."""
    raw = subprocess.run(['ffmpeg', '-v', 'error', '-i', death, '-ar', str(F.SR), '-ac', '2', '-f', 'f32le', '-'], capture_output=True, check=True).stdout
    y = np.frombuffer(raw, np.float32).reshape(-1, 2)
    cap = cv2.VideoCapture(death)
    n = int(round(cap.get(cv2.CAP_PROP_FRAME_COUNT) / FPS * F.SR))        # (where the credits' first picture is)
    y = np.concatenate([y[:n], np.zeros((max(0, n - len(y)), 2), np.float32)])
    end = level(pcm('a'))[-3 * F.SR:].mean(1)
    tail = y[-5 * F.SR:].mean(1)
    size = 1 << 20
    c = np.fft.irfft(np.fft.rfft(tail, size) * np.conj(np.fft.rfft(end, size)), size)[:len(tail)]
    # (what is cut off at the death's end counts as silence: the first part may run on past its last picture)
    i = int(np.argmax(c))
    m = min(len(end), len(tail) - i)
    like = float(tail[i:i + m] @ end[:m] / np.sqrt((tail[i:i + m] ** 2).sum() * (end[:m] ** 2).sum() + 1e-9))
    seam = n - len(tail) + i + len(end)
    if like < 0.8 or abs(seam - n) > F.SR // 2:
        print('! the first part of the song does not end where the death does (likeness %.2f, %+.3f s): the second begins with the credits' % (like, (seam - n) / F.SR))
        seam = n
    b = song()
    z = np.zeros((n + len(b), 2), np.float32)
    z[:n] = y
    seam = min(seam, n)
    z[seam:seam + len(b)] = b[:len(z) - seam]
    wav, lst = out[:-4] + '.wav', out[:-4] + '.txt'
    write(z, wav)
    with open(lst, 'w') as f:
        f.writelines("file '%s'\n" % os.path.abspath(p) for p in (death, OUT))
    same = extradata(death) == extradata(OUT)
    ffmpeg('-f', 'concat', '-safe', '0', '-i', lst, '-i', wav, '-map', '0:v', '-map', '1:a', *(['-c:v', 'copy'] if same else ['-c:v', 'libx264', '-pix_fmt', 'yuv420p', '-crf', '18']),
           '-c:a', 'aac', '-b:a', '160k', out)
    os.remove(wav)
    os.remove(lst)
    print(out, '%.2f s, the credits from %.2f; the song goes on %.1f ms before them (likeness %.3f), loudest %.2f%s' % (
        len(z) / F.SR, n / F.SR, (n - seam) / F.SR * 1000, like, np.abs(z).max(), '' if same else '; pictures encoded again'))


def still(ts, out):
    cols, rows = 3, []
    for t in ts:
        f = frame(t)
        cv2.putText(f, str(t), (8, H - 10), cv2.FONT_HERSHEY_SIMPLEX, 0.5, (255, 255, 120), 1, cv2.LINE_AA)
        f[-1], f[:, -1] = 60, 60
        rows.append(f)
    cols = min(cols, len(rows))
    rows += [np.zeros_like(rows[0])] * (-len(rows) % cols)
    Image.fromarray(np.concatenate([np.concatenate(rows[i:i + cols], 1) for i in range(0, len(rows), cols)])).save(out, quality=90)
    print(out)


if __name__ == '__main__':
    if '--still' in sys.argv:
        i = sys.argv.index('--still')
        still([int(q) for q in sys.argv[i + 1].split(',')], sys.argv[i + 2])
    elif '--join' in sys.argv:
        i = sys.argv.index('--join')
        join(sys.argv[i + 1], sys.argv[i + 2])
    else:
        film()
