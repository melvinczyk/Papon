#!/usr/bin/env python3
"""The ending as the game played it, with the sound the game made: after `./gradlew runClient -Pautoshot=play` (client/dev/Play, Film), run/film/game.mp4 and game.wav cut into parts.
    python3.11 tools/game_film.py                       lists the marks (seconds)
    python3.11 tools/game_film.py out.mp4 FROM TO [MB]  a part, FROM and TO a second or a mark (P4_SOULS, FIGHT, P5_FALL, AWAY, BACK, END, +/-seconds after it: P5_FALL-2)
    python3.11 tools/game_film.py out.jpg FROM TO N     N frames of it on a page
The sound begins when the game opens its speakers: the file's own birth against run/film/start.txt."""
import os
import re
import subprocess
import sys

HERE = os.path.join(os.path.dirname(os.path.dirname(os.path.abspath(__file__))), 'run/film')
MP4, WAV = os.path.join(HERE, 'game.mp4'), os.path.join(HERE, 'game.wav')


def marks():
    p = os.path.join(HERE, 'marks.txt')
    return [(float(a), b) for a, b in (l.split(None, 1) for l in open(p).read().splitlines() if l.strip())] if os.path.exists(p) else []


def second(q):
    m = re.fullmatch(r'([A-Za-z_0-9]*[A-Za-z_][A-Za-z_0-9]*)([+-][\d.]+)?', q)
    if not m:
        return float(q)
    return next(a for a, b in marks() if b == m[1]) + float(m[2] or 0)


def lead():
    """How long the sound had been running when the first frame was taken."""
    fix = os.path.join(HERE, 'lead.txt')
    if os.path.exists(fix):
        return float(open(fix).read())
    return float(open(os.path.join(HERE, 'start.txt')).read()) - os.stat(WAV).st_birthtime


def main():
    if len(sys.argv) < 4:
        for a, b in marks():
            print('%8.2f  %d:%02d  %s' % (a, a // 60, a % 60, b))
        return
    out, a, z = sys.argv[1], second(sys.argv[2]), second(sys.argv[3])
    if out.endswith('.jpg'):
        n = int(sys.argv[4]) if len(sys.argv) > 4 else 20
        cols = 4
        subprocess.run(['ffmpeg', '-nostdin', '-v', 'error', '-y', '-ss', str(a), '-t', str(z - a), '-i', MP4, '-vf', 'fps=%.5f,scale=480:-1,tile=%dx%d' % (n / (z - a), cols, -(-n // cols)), '-frames:v', '1', '-q:v', '3', out], check=True)
        return
    mb = float(sys.argv[4]) if len(sys.argv) > 4 else 28
    rate = max(250, min(3500, int(mb * 8000 / (z - a)) - 112))
    size = 1280 if rate > 1500 else 960 if rate > 600 else 854
    subprocess.run(['ffmpeg', '-nostdin', '-v', 'error', '-y', '-ss', '%.3f' % a, '-t', '%.3f' % (z - a), '-i', MP4, '-ss', '%.3f' % (a + lead()), '-t', '%.3f' % (z - a), '-i', WAV, '-map', '0:v', '-map', '1:a',
                    '-vf', 'scale=%d:-2' % size, '-c:v', 'h264_videotoolbox', '-b:v', '%dk' % rate, '-maxrate', '%dk' % int(rate * 1.4), '-bufsize', '%dk' % (rate * 2), '-pix_fmt', 'yuv420p', '-c:a', 'aac', '-b:a', '112k',
                    '-movflags', '+faststart', out], check=True)
    print(out, '%.1f MB' % (os.path.getsize(out) / 1e6), '%.0f s' % (z - a), '%dk' % rate)


if __name__ == '__main__':
    main()
