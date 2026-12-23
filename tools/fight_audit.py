#!/usr/bin/env python3.11
"""How the fight's films are framed, take by take (after tools/fight_draw.sh): how much of him the frame holds and which side of his face it sees.
The user (2026-12-23): too close, side profiles, no cinematography. So: a face in three-quarter (55 degrees at the most), close-ups kept for the lines
that earn them, room round him everywhere else.
  python3.11 tools/fight_audit.py [scene ...] [--all]     the takes that break it (--all: every take)"""
import json, math, os, sys
OUT = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'build', 'fight', 'draw')
SCENES = ['unmasking', 'salt', 'coliseum', 'siempre', 'guardian', 'last_song', 'storm', 'end_of_the_world', 'farewell']
SIDE, TIGHT = 55, 1.25


def seen(fr, b, at):
    """(angle off his face, his heights the frame holds at him, is he in it)"""
    e, f = fr['eye'], math.radians(b[3])
    dx, dz = e[0] - at[0], e[2] - at[2]
    fx, fz = -math.sin(f), math.cos(f)
    ang = math.degrees(math.atan2(dx * -fz + dz * fx, dx * fx + dz * fz))
    d = math.dist(e, at)
    a = [fr['aim'][i] - e[i] for i in range(3)]
    n = math.hypot(*a) or 1
    cos = sum(a[i] / n * (at[i] - e[i]) / (d or 1) for i in range(3))
    return ang, 2 * d * math.tan(math.radians(fr['fov'] / 2)) * 0.76 / b[4], cos > math.cos(math.radians(min(85, fr['fov'] * 0.85)))


def main():
    al = '--all' in sys.argv
    for s in [a for a in sys.argv[1:] if a[0] != '-'] or SCENES:
        takes = {}
        for fr in json.load(open(os.path.join(OUT, s + '.json')))['frames']:
            takes.setdefault((fr['key'], fr['take'], fr['from']), []).append(fr)
        rows, close, total = [], 0, 0
        for (key, name, _), fs in takes.items():
            show = fs[0]['show']
            n = max(1, min(fs[0]['to'], fs[-1]['tick'] + 8) - fs[0]['from'])
            total += n
            bodies = [(f, f['him'], f['face']) for f in fs] if 'him' in show else [(f, b, [b[0], b[1] + b[4] * .76, b[2]]) for f in fs for b in f['band'] if 'singer' in show and b[5] == 0]
            if not bodies or fs[0]['pov']:
                if al: rows.append('    %-14s %-20s %4d t  %-7s %s' % (key, name, n, fs[0]['size'], ' '.join(show)))
                continue
            m = [seen(*x) for x in bodies]
            tight = min(x[1] for x in m)
            close += n * (tight < TIGHT)
            bad = (['side'] if sorted(abs(x[0]) for x in m)[len(m) // 2] > SIDE else []) + (['tight'] if tight < 0.62 else [])
            if al or bad: rows.append('  %s %-14s %-20s %4d t  %-7s angle %s  tall %s  %s' % ('!' if bad else ' ', key, name, n, fs[0]['size'], '/'.join('%d' % x[0] for x in m), '/'.join('%.2f' % x[1] for x in m), ' '.join(bad)))
        print('%s: %d takes, close %d%% of it' % (s, len(takes), 100 * close / max(1, total)))
        print('\n'.join(rows))


main()
