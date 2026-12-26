#!/usr/bin/env python3
"""The sound of a drawn clip, as the game plays it: the scene's lines and cues (build/fight/draw/<scene>.json, written by test fight/FightDraw), each from
where it is made and heard from the camera (16 blocks x its volume, panned), pitched as the game does. tools/fight_draw.py calls it for every clip."""
import functools
import json
import os
import subprocess
import sys
import wave

import numpy as np

import finale_animatic as F

SR = F.SR
# (the launcher's index is a big file, and it was read for every sound)
file_of = functools.lru_cache(None)(F.event_sound)


def reach(event):
    """How far a sound carries at volume 1 (sounds.json's attenuation_distance, 16 unless it says)."""
    global EVENTS
    EVENTS = EVENTS or json.load(open(os.path.join(F.ASSETS, 'sounds.json')))
    first = (EVENTS.get(event.split(':', 1)[1]) or {'sounds': ['']})['sounds'][0] if event.startswith('papon:') else ''
    return first.get('attenuation_distance', 16) if isinstance(first, dict) else 16


EVENTS = None


def bed(b, t0, n):
    """A loop under all of it, its level tick by tick (CrowdSounds)."""
    y = F.pcm(file_of(b['sound']), 1)
    x = int(0.5 * SR)
    k = np.linspace(0, 1, x)[:, None] ** 0.5
    y = np.concatenate([y[:x] * k + y[-x:] * k[::-1], y[x:-x]]) if y.ndim > 1 else np.concatenate([y[:x] * k[:, 0] + y[-x:] * k[::-1, 0], y[x:-x]])
    y = np.resize(y, (n, y.shape[1])) if y.ndim > 1 else np.resize(y, n)[:, None] * np.ones(2)
    # (it follows like the game's: a twelfth of the way each tick)
    v, was = [], b['level'][0]
    for want in b['level']:
        was += (want - was) * (0.5 if want < was and was - want > 0.2 else 0.16)
        v.append(was)
    return y * np.interp(t0 + np.arange(n) / SR * 20, np.arange(len(v)), v)[:, None]


def mix(scene, t0, t1):
    d = json.load(open(os.path.join(F.ROOT if hasattr(F, 'ROOT') else os.getcwd(), 'build/fight/draw', scene + '.json')))
    n = int((t1 - t0 + 1) / 20 * SR)
    out, cam, lost = np.zeros((n, 2), np.float32), d['camera'], []
    for b in d.get('beds', []):
        out += bed(b, t0, n).astype(np.float32)
    # the music, a little under him (VoiceDuck.music)
    under = np.ones(n)
    for c in d['cues']:
        if '.boss2.' in c['sound'] or c.get('yields'):
            a, m = int((c['at'] - t0) / 20 * SR), len(F.pcm(file_of(c['sound']), 1))
            if c.get('yields'):                        # (VoiceDuck.MUSIC_UNDER_BAND)
                under[max(0, a):max(0, a + m)] = np.minimum(under[max(0, a):max(0, a + m)], 0.5)
                continue
            under[max(0, a):max(0, a + m)] = 0.45 if scene in ('apology', 'death') else 0.6 if d.get('beds') else 0.8                  # (VoiceDuck.MUSIC_UNDER_HOUSE)
    if scene == 'death':                               # (down and up again as VoiceDuck eases it: a third of the way a tick, and an eighth)
        v, was = [], 1.0
        for want in under[::SR // 20]:
            was += (want - was) * (0.3 if want < was else 0.12)
            v.append(was)
        under = np.interp(np.arange(n), np.arange(len(v)) * (SR // 20), v)
    if 'song' in d:                                    # (tick by tick: GuardianScene.song, as VoiceDuck follows it)
        v, was = [], 1.0
        for want in d['song']:
            was += (want - was) * (0.3 if want < was else 0.12)
            v.append(was)
        under = np.interp(t0 + np.arange(n) / SR * 20, np.arange(len(v)), v)
    talk = [(c['at'], c['at'] + len(F.pcm(file_of(c['sound']), 1)) / SR * 20) for c in d['cues'] if '.boss2.' in c['sound'] or c.get('yields')]     # (front, yields: his band's, GuardianBand)
    # the stands' own voices in his arrival and his apology: down under him however long ago they began (SoundMix.Stands)
    hush, was = [], 1.0
    for i in range(t1 + 2):
        want = 0.22 if any(x - 2 <= i <= z + 6 for x, z in talk) else 1.0
        was += (want - was) * (0.6 if want < was else 0.1)
        hush.append(was)
    hush = np.interp(t0 + np.arange(n) / SR * 20, np.arange(len(hush)), hush)
    for c in d['cues']:
        path = file_of(c['sound'])
        if not path or not os.path.exists(path):
            lost.append(c['sound'])
            continue
        long_, start = c.get('music'), c['at'] - c.get('pre', 0) * 20
        stands = scene in ('wake', 'apology', 'guardian') and c['sound'].startswith(('papon:aura.roar', 'papon:aura.swoon', 'papon:aura.chant', 'papon:crowd.'))
        if not (t0 <= c['at'] <= t1 or long_ and c['at'] <= t1):
            continue
        s = cam[min(c['at'], len(cam) - 1)]
        y, gains = F.pcm(path, c['pitch']), np.ones(2)
        ear = any(q in c['sound'] for q in (':boss.cine_serpent_', ':boss.cine_moonlit', ':boss.cine_torn'))          # (SoundMix.Loud)
        near = '.boss2.' in c['sound'] or c.get('front') or ear                  # (SoundMix.Near)
        if s and not c.get('flat') and not near:                    # (flat: the band, the same wherever the camera is)
            eye, aim = np.array(s['eye']), np.array(s['aim'])
            v = np.array(c['pos']) - eye
            far = np.linalg.norm(v)
            r = np.cross((aim - eye) / np.linalg.norm(aim - eye), [0, 1, 0])
            side = float(v @ r / max(1e-3, np.linalg.norm(r)) / max(1.0, far))
            gains = np.array([1 - 0.5 * max(0, side), 1 + 0.5 * min(0, side)])
            # (how far off it is, for as long as it rings: the camera cuts away from it, and to it)
            carries = reach(c['sound']) * max(1.0, c['volume'])
            there = [cam[min(c['at'] + i, len(cam) - 1)] for i in range(int(len(y) / SR * 20) + 2)]
            follow = np.repeat([max(0.0, 1 - np.linalg.norm(np.array(c['pos']) - np.array((q or s)['eye'])) / carries) for q in there], SR // 20)[:len(y)]
            y = (y.T * np.pad(follow, (0, len(y) - len(follow)), mode='edge')).T
        if not (long_ or c.get('flat') or ':voice.' in c['sound'] or ':boss.cine_' in c['sound'] or ':boss.laser_' in c['sound'] or ':boss.giant_' in c['sound']):
            gains = gains * (0.5 if stands else 0.185 if any(x <= c['at'] < z for x, z in talk) else 0.5)          # (SoundMix.FIGHT, VoiceDuck.get)
        if c.get('front'):
            gains = np.ones(2) / max(0.1, c['volume'])
        elif ':voice.band.' in c['sound'] and '.count' not in c['sound'] and not c.get('flat'):
            gains = gains * 0.62                                                                   # (SoundMix.BAND)
        a = int((start - t0) / 20 * SR)
        if 'until' in c:                               # (cut short: it goes as the next comes in)
            m = int((c['until'] - start) / 20 * SR)
            tail = int(0.35 * SR)
            y = y[:m + tail].copy()
            y[m:] = (y[m:].T * np.linspace(1, 0, len(y[m:]))).T
        if a < 0:
            y, a = y[-a:], 0
        m = min(n - a, len(y))
        if m <= 0:
            continue
        out[a:a + m] += ((y[:m] * min(1.0, c['volume']) * gains).T * (.4 + .6 * hush[a:a + m] if ear else hush[a:a + m] if stands else under[a:a + m] if long_ or '.amor_eterno.' in c['sound'] or 'song' in d and ':music.' in c['sound'] else 1)).T.astype(np.float32)
    if lost:
        print('  ! no such sound: ' + ', '.join(sorted(set(lost))))
    return out


def onto(video, scene, t0, t1):
    y = mix(scene, t0, t1)
    peak = np.abs(y).max()
    y = np.tanh(y * 1.2) if peak > 0.8 else y
    wav, out = video[:-4] + '.wav', video[:-4] + '_sound.mp4'
    with wave.open(wav, 'wb') as w:
        w.setnchannels(2)
        w.setsampwidth(2)
        w.setframerate(SR)
        w.writeframes((np.clip(y, -1, 1) * 32000).astype('<i2').tobytes())
    subprocess.run(['ffmpeg', '-v', 'error', '-y', '-i', video, '-i', wav, '-c:v', 'libx264', '-pix_fmt', 'yuv420p', '-crf', '18', '-c:a', 'aac', '-b:a', '160k', '-shortest', out], check=True)
    os.remove(wav)
    return out


if __name__ == '__main__':
    print(onto(sys.argv[1], sys.argv[2], int(sys.argv[3]), int(sys.argv[4])))
