"""Two of them with their hands on each other (2026-12-24, scene 6: the band's goodbyes, his dance): where an arm of the one goes to be on the other, on the rig all of them share (Papon, his
band, the muchachas: arms hung at (+-8, 11, 0), 8 px of them; tools/fight_body.py). A place is in the rig's own pixels: y up, in front of him is -z, his right hand is at -x."""
import math

import numpy as np

import fight_body as FB

ARM = 6.5


def px(blocks, scale):
    return blocks * 16 / scale


def facing(ahead, side, up, wide, tall=None):
    """A place {@code ahead} blocks in front of him, {@code side} to his left, {@code up} off the ground, for one drawn {@code wide} (x {@code tall}) times the rig."""
    return np.array([px(side, wide), px(up, tall or wide), -px(ahead, wide)])


_last = {}


def reach(side, to, ahead=0.0, most=2.2, lean=(0, 0, 0)):
    """The turn and the stretch that put the end of that arm there, its shoulder {@code ahead} px forward; and how far off it still is. {@code lean}: his torso's own turn, taken off."""
    g = -1 if side == 'r' else 1
    root = np.array([0, 12.0, 0])
    L = FB.turn(lean)
    p = L.T @ (np.asarray(to, float) - root) + root
    v = p - (FB.PIVOT[side] + [0, 0, -ahead])
    # (the fist hangs 2 px out from the line of the shoulder)
    n = np.linalg.norm(v)
    k = min(most, max(0.8, math.sqrt(max(1e-6, n * n - 4)) / ARM))
    rest = np.array([2.0 * g, -ARM * k, 0])
    a, b = rest / np.linalg.norm(rest), v / n
    # the shortest way round from hanging down to there
    c, s = float(a @ b), np.cross(a, b)
    if c < -.9995:
        M = np.diag([1.0, -1.0, -1.0])
    else:
        K = np.array([[0, -s[2], s[1]], [s[2], 0, -s[0]], [-s[1], s[0], 0]])
        M = np.eye(3) + K + K @ K / (1 + c)
    r = FB.keys(M)
    return r, round(k, 3), round(float(n - np.linalg.norm(rest)), 2)


def near(r, last):
    """The same turn, by the way that is nearest to the one before."""
    return [round(v + 360 * round((w - v) / 360), 1) for v, w in zip(r, last)]


# ------------------------------------------------------------------ his dance with her (boss/GuardianScene: across, apart, girl)

HIM, HER = 2.25, 1.6
BEAT = 11.3778 / 24


def ramp(t, a, b):
    k = max(0.0, min(1.0, (t - a) / (b - a)))
    return k * k * (3 - 2 * k)


def lerp(k, a, b):
    return a + (b - a) * k


def hers(t, b):
    """Where she is, of him, blocks: (x, z), the house's own way round: x to his left, z out to the house (GuardianScene.hers)."""
    w, down, n = ramp(t, b('twirl') + .2, b('holds') - .2), ramp(t, b('dip') - .25, b('dip') + .15), b('never')
    r = lerp(w, 3.0, 2.0) + 1.9 * (ramp(t, n + 2.5, n + 2.95) - ramp(t, n + 3.15, n + 3.7)) + .1 * down
    return math.cos(math.pi * w) * r, math.sin(math.pi * w) * 2.3 + .25 * down


def turned(t, b, he):
    """GuardianScene.turned."""
    k = ramp(t, b('step'), b('step') + .3) * (1 - ramp(t, b('twirl') - .4, b('twirl')))
    w, down, n = ramp(t, b('twirl') + .2, b('holds') - .2), ramp(t, b('dip') - .25, b('dip') + .15), math.sin((t - b('step')) / BEAT * math.pi)
    return lerp(w, -20 * ramp(t, b('her') - .3, b('her') + .3) + 13 * k * n, 9) + 14 * down if he else lerp(w, 20 - 13 * k * n, -11) - 5 * down


def place(t, b, he, x, y, z):
    """A place given from where he stands (blocks: x to his left as he faces the house, y up, z out to it), in the px of the one or the other as he or she is turned just then."""
    if not he:
        hx, hz = hers(t, b)
        x, z = x - hx, z - hz
    y_ = math.radians(turned(t, b, he))
    return facing(-x * math.sin(y_) + z * math.cos(y_), x * math.cos(y_) + z * math.sin(y_), y, HIM if he else HER)


def joined(b):
    """His left and her right, till she goes round: [(t, (x, y, z), ease)], from where he stands."""
    IO = 'easeInOutSine'
    her, step, twirl = b('her'), b('step'), b('twirl')
    l = [(her + .9, (1.55, .75, 1.0), IO), (her + 1.45, (1.5, 1.15, 1.1), IO)]
    i, t = 0, step
    while t < twirl - .3:
        l.append((t + BEAT * .5, (1.5, 1.55 if i % 2 else .95, 1.15), IO))
        i, t = i + 1, t + BEAT
    return l
