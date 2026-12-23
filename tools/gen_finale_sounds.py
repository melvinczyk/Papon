"""The finale's own sounds (synthesized: tools/sfx.py), into sounds/finale/ and sounds.json:

  finale.night   a 12 s seamless loop: field crickets near and far (each its own pitch and tempo, chirps of 3-4 pulses), a distant
                 chorus of tree crickets, a breath of wind. Act I's night at the truck (OfrendaScript: comes in first, out of the black).

  finale.wail1..3, sob, honk, sniff, gasp, scream, thud: the mourners (they never speak: they howl, hiccup, honk into a hanky, gasp
                 as one when he comes out of his photo, run off screaming, and the big one hits the ground twice). Little potato
                 voices, cartoon-sized grief. Cues and their sources: finale/Ofrenda.CUES.

  finale.ting, swoosh, burst, phase, blow, shimmer, crickets: his: the glint on his tooth, flying by, the blast out of the photo, his
                 hand going through somebody, the candle, the photo waking, the awkward silence.

  python3 tools/gen_finale_sounds.py [--only a,b] [--sheet out.png]
  python3 tools/gen_finale_sounds.py --real    the user's own recordings (tools/src/finale/*.mp3, gitignored), 2026-12-21: "we want to use
                 real sounds": finale.night and crickets (cricket.mp3), outside, hubbub, inside, after (loops), cheer_big, cheer, cheer_small
"""
import os
import sys

import numpy as np

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import geo_util  # noqa: E402
import sfx  # noqa: E402
from sfx import SR, TAU  # noqa: E402

OUT = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'src', 'main', 'resources', 'assets', 'papon', 'sounds', 'finale')
LOOP = 12.0


def cricket(f, period, pulses, gain, pan_seed, start=0.0):
    """One field cricket: every `period` s a chirp of `pulses` sine pulses at `f` (each 14 ms, 13 ms apart, a little falling), its
    period a divisor of the loop so it comes round exactly; now and then a chirp left out (it pauses), never at the seam."""
    n = int(LOOP * SR)
    y = np.zeros(n)
    rng = sfx.rng_of(pan_seed)
    k = int(round(LOOP / period))
    period = LOOP / k
    pulse = int(0.014 * SR)
    gap = int(0.013 * SR)
    env = np.sin(np.linspace(0, np.pi, pulse)) ** 1.5
    t = np.arange(pulse) / SR
    for i in range(k):
        if 0 < i < k - 1 and rng.random() < 0.12:
            continue
        at = int(((start + i * period) % LOOP) * SR)
        for p in range(pulses):
            ff = f * (1 - 0.012 * p) * (1 + rng.normal(0, 0.002))
            s = np.sin(TAU * ff * t + rng.random() * TAU) + 0.18 * np.sin(TAU * 2 * ff * t)
            a = at + p * (pulse + gap)
            idx = (np.arange(pulse) + a) % n
            y[idx] += s * env * (0.85 + 0.15 * rng.random())
    return y * gain


def chorus(gain, seed):
    """Tree crickets far off: a steady trill near 2.9 kHz (noise in a narrow band, beating at ~40 Hz), very low."""
    n = int(LOOP * SR)
    rng = sfx.rng_of(seed)
    x = rng.normal(0, 1, n + SR)
    band = sfx.bp(x, 2700, 3150, order=3)[:n]
    t = np.arange(n) / SR
    trill = 0.55 + 0.45 * np.sin(TAU * 40 * t) ** 2
    swell = 0.8 + 0.2 * np.sin(TAU * t / LOOP * 2)
    return band * trill * swell * gain


def wind(gain, seed):
    n = int(LOOP * SR)
    rng = sfx.rng_of(seed)
    x = sfx.lp(rng.normal(0, 1, n), 420, order=2)
    t = np.arange(n) / SR
    gust = 0.6 + 0.4 * np.sin(TAU * t / LOOP + 1.3) * np.sin(TAU * 3 * t / LOOP)
    return x * gust * gain




def night():
    parts = [
        cricket(4480, 0.60, 3, 1.00, 1, 0.05),     # the near one, left of the altar
        cricket(4210, 0.48, 4, 0.55, 2, 0.21),
        cricket(4720, 0.75, 3, 0.32, 3, 0.37),
        cricket(3990, 0.40, 3, 0.20, 4, 0.11),     # far, quick
        cricket(4600, 0.92, 4, 0.14, 5, 0.66),
    ]
    y = sum(parts)
    # the room: the chirps in a little night air (the reverb's tail folded back over the start so the loop is seamless)
    n = len(y)
    wet = sfx.reverb(np.concatenate([y, y[:SR]]), sec=1.2, wet=0.35, dark=6500)
    tail = wet[n:n + SR] if len(wet) > n else np.zeros(SR)
    y = wet[:n].copy()
    y[:len(tail)] += tail[:min(len(tail), n)]
    y = y + chorus(0.035, 9) + wind(0.05, 11)
    return y / (np.abs(y).max() + 1e-9) * 0.8


# ------------------------------------------------------------------ the mourners

def contour(points):
    """A pitch (or gain) contour from (seconds, value) points, smoothly joined, as a function of t (an array)."""
    xs, ys = zip(*points)
    return lambda t: np.interp(t, xs, ys)


def breaks(t, at, width=0.05, depth=0.85):
    """Sob breaks: the voice catches (dips) at each time in `at`."""
    g = np.ones_like(t)
    for a in at:
        g *= 1 - depth * np.exp(-0.5 * ((t - a) / width) ** 2)
    return g


def wail(f, dur, shape, vowel, seed, catches=(), wobble=0.03):
    t = sfx.tt(dur)
    y = sfx.voice(f, dur, vowel, vib=6.8, vib_depth=wobble, rise=0.08, breath=0.16, seed=seed, glide=contour(shape))
    env = np.minimum(1, t / 0.06) * np.clip((dur - t) / 0.35, 0, 1) * breaks(t, catches)
    return y * env


def wail1():
    """The big one: a long low howl up an octave and down, breaking three times."""
    y = wail(300, 2.8, [(0, 0.8), (0.35, 1.55), (1.2, 1.4), (2.0, 1.05), (2.8, 0.85)], 'ah', 21, (0.9, 1.5, 2.1), 0.035)
    y = sfx.mix(y, (wail(300, 0.5, [(0, 1.0), (0.5, 0.9)], 'oh', 22) * 0.5, 2.85))
    return sfx.norm(sfx.reverb(y, 1.0, 0.18, dark=5000), 0.9)


def wail2():
    """Two howls, higher: "aaa-OOOOH"."""
    y = sfx.mix(wail(420, 0.9, [(0, 0.9), (0.3, 1.3), (0.9, 1.1)], 'ah', 31, (0.6,)),
                (wail(420, 1.7, [(0, 1.1), (0.25, 1.6), (1.0, 1.35), (1.7, 0.95)], 'oh', 32, (0.8, 1.25), 0.04), 0.8))
    return sfx.norm(sfx.reverb(y, 1.0, 0.18, dark=5000), 0.9)


def wail3():
    """"Waaah-ha-ha-haaa": a rising cry falling apart into hiccups."""
    y = wail(380, 2.2, [(0, 0.85), (0.45, 1.5), (0.9, 1.45), (1.1, 1.25), (1.3, 1.4), (1.5, 1.2), (1.7, 1.35), (2.2, 0.9)], 'ah', 41,
             (1.0, 1.2, 1.4, 1.6), 0.03)
    return sfx.norm(sfx.reverb(y, 1.0, 0.18, dark=5000), 0.9)


def sob():
    """Four hiccuping sobs ("uh-hu-hu-huh"), then a long shaky breath in."""
    parts = []
    for i, (at, f) in enumerate(((0.0, 520), (0.2, 560), (0.38, 600), (0.58, 640))):
        d = 0.15
        t = sfx.tt(d)
        y = sfx.voice(f, d, 'oh', breath=0.35, seed=50 + i, glide=contour([(0, 1.2), (0.04, 1.0), (d, 0.82)]))
        parts.append((y * np.sin(np.pi * np.clip(t / d, 0, 1)) ** 0.6, at))
    n = int(0.9 * SR)
    t = np.arange(n) / SR
    air = sfx.sweep_bp(sfx.rng_of(57).normal(0, 1, n), 1400 + 1500 * t / 0.9, 0.35) * (0.6 + 0.4 * np.sin(sfx.TAU * 9 * t) ** 2)
    air *= np.minimum(1, t / 0.15) * np.clip((0.9 - t) / 0.2, 0, 1)
    parts.append((sfx.norm(air, 0.35), 0.82))
    return sfx.norm(sfx.reverb(sfx.mix(*parts), 0.8, 0.12), 0.85)


def honk():
    """Into the hanky: a goose of a nose-blow, buzzing and fluttering, a squeak at the end."""
    dur = 0.85
    t = sfx.tt(dur)
    r = sfx.rng_of(61)
    fr = contour([(0, 170), (0.1, 210), (0.55, 235), (0.7, 250), (0.85, 260)])(t)
    ph = np.cumsum(sfx.TAU * fr / SR)
    buzz = sfx.saw(ph) * (0.75 + 0.25 * np.sin(sfx.TAU * 31 * t))
    nose = sfx.bp(buzz, 260, 1400) + 0.5 * sfx.bp(r.normal(0, 1, len(t)), 500, 2400)
    env = np.minimum(1, t / 0.015) * np.clip((0.72 - t) / 0.12, 0, 1) * (1 + 0.3 * np.exp(-t * 10))
    squeak_t = sfx.tt(0.16)
    squeak = np.sin(np.cumsum(sfx.TAU * (900 + 1400 * squeak_t / 0.16) / SR)) * np.sin(np.pi * squeak_t / 0.16) * 0.35
    y = sfx.mix(nose * env, (squeak, 0.68))
    return sfx.norm(sfx.soft(sfx.reverb(y, 0.6, 0.1), 1.6), 0.9)


def sniff():
    """A sharp double sniff, cut short."""
    r = sfx.rng_of(71)
    parts = []
    for i, at in enumerate((0.0, 0.16)):
        d = 0.11
        t = sfx.tt(d)
        y = sfx.bp(r.normal(0, 1, len(t)), 2200, 7000) * np.sin(np.pi * t / d) ** 0.5 * (0.7 + 0.3 * i)
        parts.append((y, at))
    return sfx.norm(sfx.mix(*parts), 0.8)


def gasp():
    """Five of them at once: a sharp "HAH!" sucked in, then a quavering "oooh"."""
    parts = []
    for i, (f, off) in enumerate(((560, 0.0), (640, 0.012), (470, 0.025), (720, 0.033), (520, 0.041))):
        d = 0.28
        t = sfx.tt(d)
        hah = sfx.voice(f, d, 'ah', breath=0.9, seed=80 + i, glide=contour([(0, 0.95), (0.1, 1.3), (d, 1.35)]))
        parts.append((hah * np.minimum(1, t / 0.01) * np.clip((d - t) / 0.08, 0, 1), off))
        d2 = 1.0
        t2 = sfx.tt(d2)
        ooh = sfx.voice(f * 1.15, d2, 'oo', vib=9, vib_depth=0.04, breath=0.3, seed=90 + i)
        parts.append((ooh * np.minimum(1, t2 / 0.15) * np.clip((d2 - t2) / 0.4, 0, 1) * 0.45, 0.36 + off))
    return sfx.norm(sfx.reverb(sfx.mix(*parts), 1.0, 0.15), 0.9)


def scream():
    """Four of them running for their lives: high wobbling screams that go away (quieter, duller) as they run."""
    dur = 3.2
    parts = []
    for i, (f, vowel, off) in enumerate(((720, 'ee', 0.0), (840, 'ah', 0.08), (620, 'ah', 0.15), (980, 'ee', 0.05))):
        t = sfx.tt(dur - off)
        shape = [(0, 0.85), (0.15, 1.25), (0.6, 1.15), (0.9, 1.3), (1.5, 1.1), (1.9, 1.28), (2.5, 1.05), (dur, 0.95)]
        y = sfx.voice(f, dur - off, vowel, vib=7.5 + i, vib_depth=0.05, breath=0.25, seed=100 + i, glide=contour(shape))
        y *= np.minimum(1, t / 0.04) * breaks(t, (1.1 + 0.2 * i, 2.2 + 0.1 * i), 0.06, 0.9)
        parts.append((y, off))
    y = sfx.mix(*parts)
    t = np.arange(len(y)) / SR
    y = sfx.sweep_lp(y * np.clip(1.15 - t / dur, 0, 1) ** 1.5, 9000 - 6500 * np.clip(t / dur, 0, 1))
    return sfx.norm(sfx.reverb(y, 1.4, 0.25, dark=4500), 0.9)


def thud():
    """Flat on its back in the grass: one heavy thump, a little bounce, the grass."""
    r = sfx.rng_of(121)
    y = sfx.mix(sfx.drum(58, 0.9, 0.35, seed=122), (sfx.drum(70, 0.4, 0.2, seed=123) * 0.3, 0.12),
                sfx.lp(sfx.crackle(int(0.4 * SR), 600, 1.0, seed=124), 3000) * 0.2)
    y += sfx.fit(sfx.bp(r.normal(0, 1, int(0.3 * SR)), 1500, 6000) * np.exp(-sfx.tt(0.3) * 14) * 0.25, len(y))
    return sfx.norm(sfx.soft(y, 1.4), 0.95)


def pop():
    """His POP out of the photo: a cork out of a bottle (a click, a quick falling whoop) and a ghostly shimmer after it."""
    r = sfx.rng_of(131)
    n = int(0.9 * SR)
    t = np.arange(n) / SR
    f = 260 + 900 * np.exp(-t / 0.035)
    whoop = np.sin(2 * np.pi * np.cumsum(f) / SR) * np.exp(-t / 0.07)
    click = r.normal(0, 1, n) * np.exp(-t / 0.004)
    shimmer = sum(np.sin(2 * np.pi * fr * t + k) for k, fr in enumerate((1760, 2349, 2637, 3520))) * np.exp(-t / 0.3) * 0.08
    shimmer *= np.clip(t / 0.05, 0, 1)
    return sfx.norm(sfx.soft(whoop * 0.9 + sfx.lp(click, 4000) * 0.5 + shimmer, 1.2), 0.9)


# ------------------------------------------------------------------ the showman's (2026-12-17)

def ting():
    """The glint on his tooth: one bright little bell with a twinkle after it."""
    d = 1.1
    t = sfx.tt(d)
    y = sum(a * np.sin(TAU * f * t) * np.exp(-t * k) for f, a, k in ((3520, 1.0, 6), (5274, 0.5, 8), (7040, 0.35, 10), (10548, 0.12, 16)))
    for i, at in enumerate((0.07, 0.13, 0.2)):
        f = 5274 * 2 ** ((i * 3) / 12)
        tt = np.clip(t - at, 0, None)
        y += 0.18 * np.sin(TAU * f * tt) * np.exp(-tt * 18) * (t > at)
    return sfx.norm(sfx.reverb(y * np.minimum(1, t / 0.002), 1.2, 0.22, dark=9000), 0.8)


def swoosh():
    """He goes by: air rising and falling, with a ghostly hum bent by his speed in it."""
    d = 0.75
    t = sfx.tt(d)
    u = t / d
    air = sfx.sweep_bp(sfx.rng_of(141).normal(0, 1, len(t)), 500 + 2600 * np.sin(np.pi * u) ** 1.5, 0.6)
    hum = np.sin(np.cumsum(TAU * (330 + 220 * np.sin(np.pi * u)) / SR)) * 0.12
    env = np.sin(np.pi * u ** 0.7) ** 1.6
    return sfx.norm(sfx.reverb((sfx.norm(air, 1) + hum) * env, 0.9, 0.2, dark=6000), 0.85)


def burst():
    """The blast out of the photo: a deep soft boom, a rush of air going outward, glitter raining down after."""
    d = 2.4
    t = sfx.tt(d)
    r = sfx.rng_of(151)
    boom = sfx.fit(sfx.drum(46, 1.4, 0.5, seed=152), len(t)) * 1.1
    rush = sfx.sweep_lp(r.normal(0, 1, len(t)), 300 + 7000 * np.exp(-t * 4)) * np.exp(-t * 3.2) * np.minimum(1, t / 0.01)
    y = boom + sfx.norm(rush, 0.6)
    for i in range(26):                       # glitter: little bells falling
        at, f = 0.15 + 1.5 * r.random() ** 1.3, 2200 * 2 ** (r.integers(0, 12) * 2 / 12)
        tt = np.clip(t - at, 0, None)
        y += 0.05 * np.sin(TAU * f * tt) * np.exp(-tt * 12) * (t > at)
    chord = sum(np.sin(TAU * f * t + k) for k, f in enumerate((392, 494, 587, 784))) * 0.05 * np.minimum(1, t / 0.03) * np.exp(-t * 2)
    return sfx.norm(sfx.soft(sfx.reverb(y + chord, 1.8, 0.25, dark=6000), 1.5), 0.95)


def phase():
    """His hand through somebody (or him through a van): a soft "vwoomp", hollow, with a wobble."""
    d = 0.55
    t = sfx.tt(d)
    f = 190 + 260 * np.exp(-((t - 0.16) / 0.1) ** 2)
    y = np.sin(np.cumsum(TAU * f / SR)) * (0.75 + 0.25 * np.sin(TAU * 17 * t))
    y += 0.5 * np.sin(np.cumsum(TAU * f * 1.5 / SR))
    air = sfx.sweep_bp(sfx.rng_of(161).normal(0, 1, len(t)), 700 + 1500 * np.sin(np.pi * t / d), 0.5)
    env = np.sin(np.pi * np.clip(t / d, 0, 1)) ** 1.3
    return sfx.norm(sfx.reverb((y + sfx.norm(air, 0.5)) * env, 1.0, 0.3, dark=4500), 0.8)


def blow():
    """He blows out a candle that isn't his: a breath in, a long "fffff"."""
    d = 0.95
    t = sfx.tt(d)
    r = sfx.rng_of(171).normal(0, 1, len(t))
    inn = sfx.bp(r, 1500, 5000) * np.sin(np.pi * np.clip(t / 0.28, 0, 1)) * 0.25
    out = sfx.bp(r[::-1], 500, 3600) * np.clip((t - 0.32) / 0.05, 0, 1) * np.clip((0.9 - t) / 0.3, 0, 1)
    return sfx.norm(sfx.mix(sfx.norm(inn, 0.3), sfx.norm(out, 0.9)), 0.8)


def shimmer():
    """The candles go blue, the photo wakes: a cold rising chord with a whisper in it."""
    d = 3.0
    t = sfx.tt(d)
    y = np.zeros(len(t))
    for i, f in enumerate((587, 880, 1109, 1480, 2217)):
        env = np.clip((t - 0.12 * i) / 0.5, 0, 1) * np.clip((d - t) / 1.4, 0, 1)
        y += np.sin(TAU * f * t * (1 + 0.0006 * np.sin(TAU * (4 + i) * t)) + i) * env * (0.5 + 0.5 * np.sin(TAU * (2.1 + 0.7 * i) * t) ** 2) / (1 + 0.5 * i)
    air = sfx.sweep_bp(sfx.rng_of(181).normal(0, 1, len(t)), 900 + 2200 * t / d, 0.5) * np.sin(np.pi * t / d) ** 1.4
    return sfx.norm(sfx.reverb(y + sfx.norm(air, 0.5), 2.2, 0.35, dark=7500), 0.75)


def crickets():
    """The awkward silence: two crickets, taking turns, very near (a stand-in: REAL has the user's own)."""
    d = 3.4
    y = np.zeros(int(d * SR))
    pulse = int(0.016 * SR)
    t = np.arange(pulse) / SR
    env = np.sin(np.linspace(0, np.pi, pulse)) ** 1.4
    for f, start, gain in ((4350, 0.05, 1.0), (4710, 0.48, 0.5)):
        for c in range(4):
            for p in range(4):
                a = int((start + c * 0.82 + p * 0.031) * SR)
                if a + pulse < len(y):
                    y[a:a + pulse] += (np.sin(TAU * f * (1 - 0.01 * p) * t) + 0.2 * np.sin(TAU * 2 * f * t)) * env * gain
    return sfx.norm(sfx.reverb(y, 1.0, 0.2, dark=7000), 0.8)


SRC = os.path.join(os.path.dirname(os.path.abspath(__file__)), 'src', 'finale')


def recording(name, start=0.0, end=None, channels=2, rate=1.0):
    """A stretch of one of the user's recordings, (samples, channels) at SR; {@code rate} under 1 plays it slower and lower."""
    import subprocess
    cut = ['-ss', str(start)] + (['-to', str(end)] if end else [])
    raw = subprocess.run(['ffmpeg', '-v', 'error', *cut, '-i', os.path.join(SRC, name + '.mp3'), '-ac', str(channels), '-ar', str(int(SR / rate)), '-f', 'f32le', '-'], capture_output=True, check=True).stdout
    return np.frombuffer(raw, np.float32).astype(np.float64).reshape(-1, channels)


def looped(y, cross):
    """Seamless: the last {@code cross} s laid over the first, at equal power (a crowd is noise: equal gain would dip in the middle)."""
    n = int(cross * SR)
    u = np.linspace(0, np.pi / 2, n)[:, None]
    out = y[:-n].copy()
    out[:n] = out[:n] * np.sin(u) + y[-n:] * np.cos(u)
    return out


def faded(y, a, b):
    """In over {@code a} s, out over {@code b} s (a smooth curve, no edge)."""
    y = y.copy()
    i, o = int(a * SR), int(b * SR)
    y[:i] *= (0.5 - 0.5 * np.cos(np.linspace(0, np.pi, i)))[:, None]
    y[-o:] *= (0.5 + 0.5 * np.cos(np.linspace(0, np.pi, o)))[:, None]
    return y


def tiled(y, seconds):
    n = int(seconds * SR)
    return np.tile(y, (n // len(y) + 1, 1))[:n]


def levelled(y, lufs, peak=0.89):
    """To a loudness, never clipping (what will not fit under the peak comes out quieter: said so)."""
    import pyloudnorm
    y = y * 10 ** ((lufs - pyloudnorm.Meter(SR).integrated_loudness(y)) / 20)
    top = np.abs(y).max()
    if top > peak:
        print('   (peak: %.1f dB under the level asked)' % (20 * np.log10(top / peak)))
        y = y * peak / top
    return y


def real_night():
    """The field: his cricket, and the same one lower, slower and far off, so that the loop is not one insect for two minutes."""
    near = looped(recording('cricket', 0.1, 9.2), 0.4)
    far = looped(recording('cricket', 0.1, 9.2, rate=0.86), 0.4)[:, ::-1]
    d = 3 * len(near) / SR
    # the far one joined to itself at the loop's end as well
    return tiled(near, d) + 0.3 * looped(np.roll(tiled(far, d + 0.6), int(3.1 * SR), 0), 0.6)[:int(d * SR)]


# name: (samples, LUFS, held loop?). Loops are stereo (heard all round); the rest mono, or the game would not place them
REAL = {
    'night': lambda: (real_night(), -24, True),
    'crickets': lambda: (faded(recording('cricket', 0.12, 3.6, 1), 0.02, 0.5), -20, False),
    'outside': lambda: (looped(recording('outside'), 1.6), -23, True),
    'hubbub': lambda: (looped(recording('hubbub', 8, 72), 3), -23, True),
    'inside': lambda: (looped(recording('crowd', 1, 53), 3), -20, True),
    'after': lambda: (looped(recording('after', 38, 118), 3), -24, True),
    'cheer_big': lambda: (faded(recording('cheers', 1.0, 21.0, 1), 0.05, 6.0), -14, False),
    'cheer': lambda: (faded(recording('cheers', 1.15, 8.2, 1), 0.04, 4.2), -15, False),
    'cheer_small': lambda: (faded(recording('cheers', 11.0, 14.6, 1), 0.35, 2.2), -18, False),
}


def real(only=None):
    import soundfile as sf
    sounds = geo_util.read_sounds()
    for name, fn in REAL.items():
        if only and name not in only:
            continue
        y, lufs, bed = fn()
        y = levelled(y, lufs)
        with sf.SoundFile(os.path.join(OUT, name + '.ogg'), 'w', SR, y.shape[1], format='OGG', subtype='VORBIS') as f:
            for i in range(0, len(y), SR):
                f.write(y[i:i + SR])
        entry = {'name': 'papon:finale/' + name}
        if bed or len(y) > 10 * SR:
            entry['stream'] = True
        sounds['finale.' + name] = {'category': 'ambient' if bed else 'neutral', 'sounds': [entry]}
        edge = 20 * np.log10(np.sqrt((y[-SR // 10:] ** 2).mean()) + 1e-9), 20 * np.log10(np.sqrt((y[:SR // 10] ** 2).mean()) + 1e-9)
        print('finale.%-12s %6.2f s  %d ch  end/start %.1f / %.1f dB' % (name, len(y) / SR, y.shape[1], *edge))
    geo_util.write_sounds(sounds)


MOURNERS = {'ting': ting, 'swoosh': swoosh, 'burst': burst, 'phase': phase, 'blow': blow, 'shimmer': shimmer,
            'crickets': crickets, 'wail1': wail1, 'wail2': wail2, 'wail3': wail3, 'sob': sob, 'honk': honk, 'sniff': sniff, 'gasp': gasp, 'scream': scream,
            'thud': thud, 'pop': pop}


def main():
    only = sys.argv[sys.argv.index('--only') + 1].split(',') if '--only' in sys.argv else None
    if '--real' in sys.argv:
        return real(only)
    only = only or [n for n in ['night', *MOURNERS] if n not in REAL]     # the user's recordings are never written over by synthesized ones
    sounds = geo_util.read_sounds()
    if not only or 'night' in only:
        y = night()
        sfx.write_ogg(os.path.join(OUT, 'night.ogg'), y)
        sounds['finale.night'] = {'category': 'ambient', 'sounds': [{'name': 'papon:finale/night', 'stream': True}]}
        print('finale.night', round(len(y) / SR, 2), 's')
        if '--sheet' in sys.argv:
            sfx.spectrogram_png(np.tile(y, 2), sys.argv[sys.argv.index('--sheet') + 1], label='finale.night x2')
    for name, fn in MOURNERS.items():
        if only and name not in only:
            continue
        y = fn()
        sfx.write_ogg(os.path.join(OUT, name + '.ogg'), y)
        sounds['finale.' + name] = {'category': 'neutral', 'sounds': [{'name': 'papon:finale/' + name}]}
        print('finale.' + name, round(len(y) / SR, 2), 's')
    geo_util.write_sounds(sounds)


if __name__ == '__main__':
    main()
