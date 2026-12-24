#!/usr/bin/env python3
"""The sound of a drawn clip, as the game plays it: the scene's lines and cues (build/fight/draw/<scene>.json, written by test fight/FightDraw), each from
where it is made and heard from the camera (16 blocks x its volume, panned), pitched as the game does. tools/fight_draw.py calls it for every clip."""
import json
import os
import subprocess
import sys
import wave

import numpy as np

import finale_animatic as F

SR = F.SR


def mix(scene, t0, t1):
    d = json.load(open(os.path.join(F.ROOT if hasattr(F, 'ROOT') else os.getcwd(), 'build/fight/draw', scene + '.json')))
    n = int((t1 - t0 + 1) / 20 * SR)
    out, cam, lost = np.zeros((n, 2), np.float32), d['camera'], []
    for c in d['cues']:
        path = F.event_sound(c['sound'])
        if not path or not os.path.exists(path):
            lost.append(c['sound'])
            continue
        if not t0 <= c['at'] <= t1:
            continue
        s = cam[min(c['at'], len(cam) - 1)]
        y, gains = F.pcm(path, c['pitch']), np.ones(2)
        if s and not c.get('flat'):                    # (flat: the band and the stands' bed, the same wherever the camera is)
            eye, aim = np.array(s['eye']), np.array(s['aim'])
            v = np.array(c['pos']) - eye
            far = np.linalg.norm(v)
            r = np.cross((aim - eye) / np.linalg.norm(aim - eye), [0, 1, 0])
            side = float(v @ r / max(1e-3, np.linalg.norm(r)) / max(1.0, far))
            gains = np.array([1 - 0.5 * max(0, side), 1 + 0.5 * min(0, side)]) * max(0.0, 1 - far / (16 * max(1.0, c['volume'])))
        a = int((c['at'] - t0) / 20 * SR)
        m = min(n - a, len(y))
        out[a:a + m] += (y[:m] * min(1.0, c['volume']) * gains).astype(np.float32)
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
