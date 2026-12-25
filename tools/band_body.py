#!/usr/bin/env python3
"""The band's arms and what they play, measured on every tick of a scene as it is posed (tools/fight_draw.sh --pose "wake:@0-99999" first): an arm through him, a thing nobody holds, a horn at the lips of
a man who is not playing, a bow, a maraca or a horn in his face or through his hat, an arm over his eyes.
    python3.11 tools/band_body.py wake god tale guardian death apology      (exit 1: something is wrong)"""
import json
import os
import sys

import numpy as np

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import finale_animatic as F

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
DRAW = os.path.join(ROOT, 'build/fight/draw')
ROLES = ('singer', 'trumpet_1', 'trumpet_2', 'trumpet_3', 'violin_1', 'violin_2', 'violin_3', 'guitar', 'vihuela', 'guitarron', 'coro_1', 'coro_2', 'coro_3')
THING = ('requinto',) + ('trumpet',) * 3 + ('violin',) * 3 + ('guitar', 'vihuela', 'guitarron') + ('maraca',) * 3
GEO = {b['name']: b for b in json.load(open(os.path.join(ROOT, 'src/main/resources/assets/papon/geo/entity/mariachi.geo.json')))['minecraft:geometry'][0]['bones']}
FLOORED = ('sleep', 'startle', 'getup', 'whacked', 'jacket')


def mats(ch):
    """(ticks, 4, 4) of a bone's channels (ticks, 9), in its parent's space (geo px)."""
    r = np.stack([ch[:, 0], -ch[:, 1], -ch[:, 2]], 1)
    c, s, o = np.cos(r), np.sin(r), np.zeros(len(ch))
    i = o + 1
    X = np.array([[i, o, o], [o, c[:, 0], -s[:, 0]], [o, s[:, 0], c[:, 0]]]).transpose(2, 0, 1)
    Y = np.array([[c[:, 1], o, s[:, 1]], [o, i, o], [-s[:, 1], o, c[:, 1]]]).transpose(2, 0, 1)
    Z = np.array([[c[:, 2], -s[:, 2], o], [s[:, 2], c[:, 2], o], [o, o, i]]).transpose(2, 0, 1)
    return Z @ Y @ X * ch[:, None, 6:9], ch[:, 3:6]


class Man:
    def __init__(self, names, a):
        self.names, self.a, self.done = names, a, {}

    def world(self, b):
        """(R, t): p -> R p + t, in his torso's space."""
        if b in (None, 'torso', 'root'):
            return np.eye(3)[None], np.zeros((1, 3))
        if b not in self.done:
            R, pos = mats(self.a[:, self.names.index(b)])
            piv = np.array(GEO[b]['pivot'], float)
            t = pos + piv - R @ piv
            Rp, tp = self.world(GEO[b].get('parent'))
            self.done[b] = Rp @ R, (Rp @ t[..., None])[..., 0] + tp
        return self.done[b]

    def at(self, b, pts):
        """(ticks, points, 3)."""
        R, t = self.world(b)
        return np.einsum('nij,kj->nki', np.broadcast_to(R, (len(self.a), 3, 3)), np.asarray(pts, float)) + np.broadcast_to(t, (len(self.a), 3))[:, None]

    def inside(self, p):
        """Points of the torso's space in the body's own."""
        R, t = self.world('body')
        return np.einsum('nij,nkj->nki', np.linalg.inv(R), p - t[:, None])

    def shown(self, b):
        return self.a[:, self.names.index(b), 6] > 0.5


def depth(p, lo=(-8, 4, -8), hi=(8, 24, 8)):
    return np.minimum(p - np.array(lo), np.array(hi) - p).min(-1)


def line(a, b, n):
    return np.linspace(a, b, n)


def main():
    bad = 0
    for scene in sys.argv[1:] or ['wake', 'god', 'tale', 'guardian', 'death', 'apology']:
        P = F.Poses(DRAW, scene)
        frames = json.load(open(os.path.join(DRAW, scene + '.json')))['frames']
        ticks = [f['time'] for f in frames]
        names = P.rigs['mariachi']
        clips = json.load(open(os.path.join(DRAW, scene + '_band.json'))) if os.path.exists(os.path.join(DRAW, scene + '_band.json')) else None
        found = []
        for j, role in enumerate(ROLES):
            got = [P.get(t, 'band %d' % j) for t in ticks]
            if any(g is None for g in got):
                continue
            a = np.array([g[0] for g in got])
            wild = ~np.isfinite(a).all(2)                                      # (a sum that is no number: the game does not draw what hangs on it, and nothing below would see it)
            for b in np.flatnonzero(wild.any(0)):
                l = np.flatnonzero(wild[:, b])
                found.append((len(l), '%-10s %-34s %-12s %4d ticks from %d' % (role, 'NOT A NUMBER: ' + names[b], frames[l[0]]['key'][3:], len(l), frames[l[0]]['tick'])))
            a = np.nan_to_num(a, nan=0, posinf=0, neginf=0)
            if os.environ.get('BREAK'):                                       # (does it see anything at all: an arm out of place, a horn put back on his lips)
                a[:, names.index('arm_r'), 3:6] = 0
                a[:, names.index('trumpet'), 3:6] = 0
                a[:, names.index('hand_l'), 4] += 5
            m = Man(names, a)
            clip = np.array([clips[j][t] for t in ticks]) if clips else np.array([''] * len(ticks))
            floor = np.array([c.startswith(FLOORED) for c in clip])
            plays = np.array([c.startswith(('play', 'end_play')) for c in clip])
            holds = np.array([c.startswith(('hug', 'pump', 'gather', 'end_', 'robbed', 'catch', 'grab', 'getup', 'tip', 'hat', 'quake')) for c in clip])

            def report(what, v, limit):
                """v: how bad on each tick; over the limit for two ticks or more, by scene state and clip."""
                on = v > limit
                on &= np.roll(on, 1) | np.roll(on, -1)
                run = np.convolve(on, np.ones(5), 'same') >= 5                      # (five ticks of it: a hand on its way is let by)
                on &= np.convolve(run, np.ones(5), 'same') > 0
                keys = {}
                for i in np.flatnonzero(on):
                    keys.setdefault((frames[i]['key'], clip[i]), []).append(i)
                for (k, c), l in keys.items():
                    w = max(l, key=lambda i: v[i])
                    found.append((len(l), '%-10s %-34s %-12s %-14s %4d ticks (%d-%d), worst %.1f at %d' % (role, what, k[3:], c, len(l), frames[l[0]]['tick'], frames[l[-1]]['tick'], v[w], frames[w]['tick'])))
            hat = m.shown('sombrero') & (np.abs(m.a[:, names.index('sombrero'), 3:6]).max(1) < 1.5)
            hands = {}
            for s, g in (('r', -1), ('l', 1)):
                k = m.a[:, names.index('arm_%s_mesh' % s), 7]
                pts = np.stack([m.at('arm_' + s, [[10.0 * g, 11 - 6.5 * u, 0]]) for u in (0,)], 0)[0]
                R, t = m.world('arm_' + s)
                # (down the middle of the arm, from the end of the sleeve to the hand)
                L = np.stack([np.stack([np.full(len(k), 10.0 * g), 11 - 6.5 * k * u, np.zeros(len(k))], 1) for u in np.linspace(0.45, 1, 9)], 1)
                arm = np.einsum('nij,nkj->nki', R, L) + t[:, None]
                hands[s] = arm[:, -1]
                b = m.inside(arm)
                report('arm_%s through him' % s, np.where(floor, 0, depth(b).max(1)), 0.6)
                eye = np.abs(np.abs(b[..., 0]) - 5) < 2.6
                report('arm_%s over his eyes' % s, np.where(floor | holds, 0, (eye & (b[..., 1] > 17.2) & (b[..., 1] < 22.5) & (b[..., 2] < -8)).any(1).astype(float)), 0.5)
                brim = (np.abs(b[..., 0]) < 12.5) & (np.abs(b[..., 2]) < 12.5) & (b[..., 1] > 23) & (b[..., 1] < 27)
                report('arm_%s through his hat' % s, np.where(hat & ~holds, brim.any(1).astype(float), 0), 0.5)
            thing = THING[j]
            on = m.shown(thing) & ~floor
            things = []
            if thing == 'trumpet':
                horn = m.inside(m.at('trumpet', line([0, 10.5, -8.4], [0, 10.5, -20.9], 9)))
                things.append(('horn', horn[:, 1:], on))
                report('horn at his lips', np.where(on & ~plays, 6 - np.linalg.norm(horn[:, 0] - [0, 10.5, -8.4], axis=1), 0), 0)
                report('horn before his face', np.where(on & ~plays, ((np.abs(horn[..., 0]) < 7) & (horn[..., 1] > 9) & (horn[..., 2] < -8)).any(1).astype(float), 0), 0.5)
                g = m.at('trumpet', [[1.3, 10.1, -12.8]])[:, 0]
                report('nobody holds the horn', np.where(on & ~holds, np.linalg.norm(g - hands['l'], axis=1), 0), 2.5)
            elif thing == 'violin':
                things.append(('fiddle', m.inside(m.at('violin', line([9.996, 5.9, -9.5], [9.996, 6.9, -22], 9))), on))
                things.append(('bow', m.inside(m.at('bow', line([-10, 4, -1], [-10, 4, -16], 9))), m.shown('bow') & ~floor))
                n = m.at('violin', line([9.996, 6.6, -16], [9.996, 6.9, -22], 7))
                report('nobody holds the fiddle', np.where(on & ~holds, np.linalg.norm(n - hands['l'][:, None], axis=2).min(1), 0), 3)
            elif thing == 'maraca':
                things.append(('maraca', m.inside(m.at('maraca', line([-10, 2, 0], [-10, -4.5, 0], 6))), on))
                things.append(('mic', m.inside(m.at('hand_mic', line([10, 2, 0], [10, -3, 0], 6))), m.shown('hand_mic') & ~floor))
            else:
                n = next(c for c in GEO[thing]['cubes'] if c['size'][0] == 2)
                o, z = np.array(n['origin'], float), np.array(n['size'], float)
                top = o + z * [.5, 1, .5]
                neck = m.at(thing, line(o + z * [.5, 0, .5], top, 9))
                gone = np.array([f['robbed'] for f in frames]) if j == 0 else np.zeros(len(ticks), bool)
                report('nobody at the neck of it', np.where(on & ~holds & ~gone, np.linalg.norm(neck - hands['l'][:, None], axis=2).min(1), 0), 4)
            for n, p, shown in things:
                report(n + ' in him', np.where(shown, depth(p).max(1), 0), 0.5)
                eye = (np.abs(np.abs(p[..., 0]) - 5) < 2) & (p[..., 1] > 17.5) & (p[..., 1] < 22) & (p[..., 2] < -8)
                report(n + ' over his eyes', np.where(shown & ~plays, eye.any(1).astype(float), 0), 0.5)
                brim = (np.abs(p[..., 0]) < 12.5) & (np.abs(p[..., 2]) < 12.5) & (p[..., 1] > 23.5) & (p[..., 1] < 26.5)
                report(n + ' through his hat', np.where(shown & hat, brim.any(1).astype(float), 0), 0.5)
        found.sort(key=lambda q: -q[0])
        print('%s: %s' % (scene, 'nothing' if not found else '%d things' % len(found)))
        for _, l in found[:int(os.environ.get('MOST', 40))]:
            print('   ' + l)
        bad += len(found)
    sys.exit(bad > 0)


if __name__ == '__main__':
    main()
