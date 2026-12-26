#!/usr/bin/env python3.11
"""Where his serpents are in the storyboard of his death (tools/death_board.py): lines, then their corners by fight/BoardSnakes."""
import json
import math
import os
import subprocess

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
OUT = 'build/fight/board/snakes'
HEAD, SEG = 12.65, 12.70


def spline(knots, step=1.0, sub=60):
    k = [tuple(2 * a - b for a, b in zip(knots[0], knots[1]))] + list(knots) + [tuple(2 * a - b for a, b in zip(knots[-1], knots[-2]))]
    pts = []
    for i in range(1, len(k) - 2):
        for j in range(sub):
            t = j / sub
            pts.append(tuple(.5 * (2 * b + (c - a) * t + (2 * a - 5 * b + 4 * c - d) * t * t + (3 * b - a - 3 * c + d) * t ** 3) for a, b, c, d in zip(*k[i - 1:i + 3])))
    out, left = [pts[0]], step
    for p, q in zip(pts, pts[1:]):
        d = math.dist(p, q)
        while d >= left > 0:
            f = left / d
            p = tuple(a + (b - a) * f for a, b in zip(p, q))
            out.append(p)
            d, left = d - left, step
        left -= d
    return out


def helix(side, r0, r1, y0, y1, turns, cx=0, cz=-18):
    n = 160
    q = []
    for i in range(n + 1):
        k = i / n
        a, r = side * math.pi / 2 + math.pi * 2 * turns * (1 - k), r1 + (r0 - r1) * k
        q.append((cx + r * math.sin(a), y1 + (y0 - y1) * k, cz + r * math.cos(a)))
    return q


def pillar(side):
    """Down out of the canopy's corner, round its post, and the head leaning in beside you."""
    s = side
    q = [(s * 2.5, 11.7, -43.3), (s * 2.9, 12.3, -44.6), (s * 3.9, 13.0, -45.2), (s * 5.4, 13.4, -44.7)]
    for i in range(0, 34):
        a = math.pi / 2 * -1 + i * math.pi / 4
        q.append((s * (POST[0] + 1.55 * math.cos(a + math.pi)), 13.3 - i * .34, POST[1] + 1.55 * math.sin(a)))
    x, y, z = q[-1]
    return q + [(x + s * 3, y - .2, z + 3), (x + s * 8, y - .4, z + 5), (x + s * 14, y - .5, z + 6), (x + s * 22, y - .5, z + 5)]


POST = (5.5, -42.5)

LINES = [
    # each at the other's throat, over the whole bowl
    ('wild', 'ouros', 1, 1, spline([(-6, 40, -22), (-22, 47, -14), (-44, 36, 4), (-38, 26, 34), (-6, 34, 46), (24, 48, 30), (46, 58, 4), (50, 60, -40), (20, 66, -70)])),
    ('wild', 'boros', 1, 1, spline([(4, 38, -23), (20, 32, -20), (40, 40, -30), (54, 50, -6), (36, 60, 26), (0, 62, 24), (-30, 58, 4), (-58, 56, -20), (-60, 60, -70)])),
    # one of them low over the steps
    ('low', 'ouros', 1, 1, spline([(-7, 11, -28), (-20, 15, -18), (-34, 24, 2), (-30, 38, 28), (2, 46, 44), (38, 46, 28), (52, 50, -8), (40, 58, -50), (0, 66, -80)])),
    ('low', 'boros', 1, .6, spline([(34, 40, -60), (24, 46, -40), (4, 52, -18), (-26, 54, -4), (-50, 50, -26), (-56, 48, -60), (-40, 50, -100), (0, 54, -140)])),
    # caught as they were, their heads round to the throne
    ('turned', 'ouros', 1, .1, spline([(-15, 22, -19), (-25, 26, -9), (-38, 32, 6), (-34, 38, 34), (-4, 44, 48), (34, 46, 40), (60, 52, 10), (60, 60, -40)])),
    ('turned', 'boros', 1, .1, spline([(15, 24, -19), (25, 28, -9), (38, 35, 8), (52, 44, -14), (40, 52, -44), (6, 58, -50), (-34, 60, -36), (-60, 60, 0), (-60, 60, 50)])),
    # up, round each other
    ('spiral', 'ouros', 1, .5, spline(helix(1, 17, 9, 8, 118, 1.75), sub=8)),
    ('spiral', 'boros', 1, .5, spline(helix(-1, 17, 9, 8, 118, 1.75), sub=8)),
    # either side of you
    ('guard', 'ouros', .15, .04, pillar(-1)),
    ('guard', 'boros', .15, .04, pillar(1)),
]


def main():
    os.chdir(ROOT)
    os.makedirs('build/fight/board', exist_ok=True)
    data = []
    for name, kind, k, jaw, line in LINES:
        line = line if name != 'guard' else spline(line, 1)
        data.append(dict(name=name, kind=kind, scale=k, jaw=jaw, line=line))
        print(name, kind, 'line %d, wants %d' % (len(line), (HEAD + SEG * 17) * k))
    json.dump(data, open(OUT + '_in.json', 'w'))
    java = subprocess.check_output(['/usr/libexec/java_home', '-v', '17'], text=True).strip() + '/bin/java'
    cp = 'build/fight/classes:src/main/resources:build/finale/lib/mclib-20.jar:' + open('build/finale/sim.classpath').read().strip()
    subprocess.check_call([java + 'c', '-nowarn', '-proc:none', '-d', 'build/fight/classes', '-cp', cp, 'src/test/java/com/groid/papon/fight/BoardSnakes.java'])
    subprocess.check_call([java, '-cp', cp, 'com.groid.papon.fight.BoardSnakes', OUT + '_in.json', OUT], stderr=subprocess.DEVNULL)


if __name__ == '__main__':
    main()
