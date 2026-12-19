#!/usr/bin/env python3
"""The van turning over (2026-12-18, the user: "the sound when it turns on sounds too good of a car, it needs to sound beat up
like it barely starts"). Made with the Skyline's physical engine model (gen_skyline_sounds.Engine: blowdown pulses, headers,
pipe, muffler), its firings dropped and varied as a worn engine's are:

  caravan/start.ogg   the key; a tired battery dragging the starter over (slowing on every compression stroke, its whine
                      sagging); one cough that goes nowhere; then it catches badly: a few firings, a flare, a backfire, the
                      belt squealing, a dip where it nearly dies, and a lumpy idle missing on a cylinder, the heat shield
                      rattling. It catches at CATCH seconds (client/CaravanSounds starts the van's loops there: keep in step)
  caravan/crank.ogg   one failed try: the key, the starter dragging, giving up (the finale's dead van, cranked three times)

  python3.11 tools/gen_van_start.py              (PYTHONPATH=tools)
"""
import numpy as np

from gen_sounds import SR, save, t_of, padded_filter, peak, lowpass, highpass, band, fade
from gen_skyline_sounds import Engine, FIRING, CYL, bang, click

CATCH = 1.45


class Worn(Engine):
    """The engine, firing only where alive(t) lets it (a misfire otherwise), each firing far less even than a sound one's."""

    def __init__(self, n, rpm, load, alive, seed=0):
        super().__init__(n, rpm, load, seed=seed, idle_lope=0.6)
        self.alive = np.asarray(alive, float)

    def firings(self):
        fire = self.rpm / 60 * 3
        phase = np.cumsum(fire) / SR
        k = np.nonzero(np.diff(np.floor(phase)) > 0)[0]
        out = []
        for j, i in enumerate(k):
            cyl = FIRING[j % 6]
            if self.r.random() > self.alive[i] or (cyl == 4 and self.r.random() < 0.55):   # cylinder five's plug is fouled
                continue
            a = CYL[cyl] * (1 + self.r.normal(0, 0.16))
            out.append((i + self.r.normal(0, 0.0004) * SR, cyl, max(0.0, a), self.load[i]))
        return out


def starter(n, t, t0, t1, speed0, speed1, seed):
    """A starter motor on a weak battery between t0 and t1, cranking at speed0 sagging to speed1 (rpm): each compression stroke
    (three a turn) it labours, slows and groans lower, then whips past the top and the air chuffs out (rur-rur-rur)."""
    r = np.random.default_rng(seed)
    on = (t >= t0) & (t < t1)
    k = np.clip((t - t0) / max(t1 - t0, 1e-3), 0, 1)
    base = speed0 + (speed1 - speed0) * k
    rpm = np.zeros(n)
    effort = np.zeros(n)
    chuffs = []
    ph = 0.0
    for i in np.nonzero(on)[0]:
        g = 0.5 + 0.5 * np.cos(2 * np.pi * ph)                  # 1 at the top of a compression stroke
        g = g ** 2
        rpm[i] = base[i] * (1 - 0.7 * g)
        effort[i] = g
        before = ph
        ph += rpm[i] / 60 * 3 / SR
        if np.floor(ph + 0.08) > np.floor(before + 0.08):
            chuffs.append(i)
    motor_f = 700 * (rpm / 170) * (1 - 0.25 * effort)
    motor = np.sin(2 * np.pi * np.cumsum(motor_f) / SR) + 0.5 * np.sin(4 * np.pi * np.cumsum(motor_f) / SR + 0.4)
    motor = padded_filter(motor + 0.6 * r.normal(0, 1, n) * effort, lambda f: band(f, 200, 3000))
    gear = padded_filter(r.normal(0, 1, n), lambda f: band(f, 350, 3200) * peak(f, 1400, 3, 1.5))
    groan = padded_filter(r.normal(0, 1, n), lambda f: lowpass(f, 220, 2) * highpass(f, 30, 2))
    x = (motor / (np.std(motor) or 1) * 0.25 + gear / (np.std(gear) or 1) * 0.12) * (0.25 + 0.75 * effort)
    x += groan / (np.std(groan) or 1) * 0.35 * effort
    m = int(0.08 * SR)
    tt = t_of(m)
    for i in chuffs:
        c = padded_filter(r.normal(0, 1, m), lambda f: band(f, 90, 900)) * np.exp(-tt / 0.035) * np.clip(tt / 0.004, 0, 1)
        j = min(n - i, m)
        x[i:i + j] += c[:j] / (np.std(c) or 1) * 0.45
    env = on * np.clip((t - t0) / 0.015, 0, 1) * np.clip((t1 - t) / 0.06, 0, 1)
    return x * env


def squeal(n, t, t0, t1, seed):
    """A slipping serpentine belt: a narrow, wavering screech of noise (no clean tones: those read as a synth)."""
    r = np.random.default_rng(seed)
    s = padded_filter(r.normal(0, 1, n), lambda f: peak(f, 2300, 14, 6.0) * peak(f, 4650, 10, 2.5) * band(f, 1500, 6000))
    s /= np.std(s) or 1
    env = np.clip((t - t0) / 0.05, 0, 1) * np.clip((t1 - t) / 0.35, 0, 1) * (t < t1)
    return s * env * (0.6 + 0.4 * np.sin(2 * np.pi * 9 * t) ** 2)


def rattle(n, t, t0, rpm, seed):
    """The loose heat shield, buzzing on the idle's shakes."""
    r = np.random.default_rng(seed)
    out = np.zeros(n)
    ph = np.cumsum(rpm / 60 * 1.5) / SR
    for i in np.nonzero(np.diff(np.floor(ph)) > 0)[0]:
        if t[i] > t0 and r.random() < 0.7:
            m = min(n - i, int(0.03 * SR))
            out[i:i + m] += click(0.03, 0.0, 1.2, seed=int(r.integers(1 << 30)), tau=0.003)[:m] * (0.5 + 0.5 * r.random())
    return out


def place(x, sec, n):
    out = np.zeros(n)
    k = int(sec * SR)
    m = min(len(x), n - k)
    out[k:k + m] += x[:m]
    return out


def finish(x):
    """Peaks tamed (the backfire would set the level of everything), then to the file's level."""
    x = x / (np.percentile(np.abs(x), 99.7) or 1)
    return np.tanh(x * 0.9) / np.tanh(0.9)


def start():
    total = 4.4
    n = int(total * SR)
    t = t_of(n)
    crank = starter(n, t, 0.08, CATCH + 0.05, 150, 115, seed=1)

    # the engine: turning at the starter's speed, then caught: a flare to 1400, down, a dip to 380 where it nearly dies,
    # back up to a lumpy 690
    def rpm_of(tt):
        caught = np.clip((tt - CATCH) / 0.18, 0, 1)
        run = np.interp(tt, [CATCH, CATCH + 0.3, CATCH + 0.7, CATCH + 1.05, CATCH + 1.35, CATCH + 1.9, total],
                        [300, 1400, 900, 380, 560, 700, 690])
        lope = 1 + 0.06 * np.sin(2 * np.pi * 1.3 * tt) + 0.04 * np.sin(2 * np.pi * 0.47 * tt)
        return np.where(tt < CATCH, 170, run * lope * caught + 170 * (1 - caught))

    load = np.clip(0.75 - np.abs(t - CATCH - 0.2) / 0.6, 0.18, 0.75) * (t > CATCH - 0.05) + 0.1
    # where it fires: one cough while cranking, a stumble as it catches, missing through the dip, rough after
    alive = np.where(t < CATCH, 0.0, 1.0)
    alive[(t > 0.72) & (t < 0.78)] = 1.0
    alive = np.where((t >= CATCH) & (t < CATCH + 0.25), 0.55, alive)
    alive = np.where((t >= CATCH + 0.85) & (t < CATCH + 1.3), 0.62, alive)
    alive = np.where(t >= CATCH + 1.3, 0.86, alive)
    eng = Worn(n, rpm_of(t), load, alive, seed=7).render()
    eng /= np.max(np.abs(eng)) or 1
    x = crank / (np.max(np.abs(crank)) or 1) * 0.55 + eng
    x += place(click(0.06, 0.0, 1.0, seed=3, tau=0.004), 0.0, n) * 0.5                    # the key
    x += place(bang(0.6, 1.2, seed=5), CATCH + 0.42, n) * 1.3                              # the backfire
    x += place(bang(0.35, 0.5, seed=6), CATCH + 1.0, n) * 0.5                              # a pop in the dip
    x += squeal(n, t, CATCH + 0.08, CATCH + 0.85, seed=9) * 0.12
    x += rattle(n, t, CATCH + 1.3, rpm_of(t), seed=10) * 0.12
    save('caravan/start.ogg', fade(finish(x), 0.002, 0.4))


def crank():
    """One failed try, short (the finale cranks it three times, 0.75 s apart, pitching each lower: the battery dying)."""
    total = 0.85
    n = int(total * SR)
    t = t_of(n)
    x = starter(n, t, 0.06, 0.78, 130, 95, seed=21)
    x /= np.max(np.abs(x)) or 1
    x += place(click(0.06, 0.0, 1.0, seed=22, tau=0.004), 0.0, n) * 0.5
    x += place(click(0.05, 0.0, 0.6, seed=23, tau=0.005), 0.79, n) * 0.35                  # the solenoid letting go
    save('caravan/crank.ogg', fade(finish(x), 0.002, 0.05))


if __name__ == '__main__':
    start()
    crank()
