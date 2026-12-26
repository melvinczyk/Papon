"""Scene 6's own sounds (boss/GuardianCues): thirteen souls going into one man; black, and a heart; light that comes to him in it; two
eyes, twice; every lamp in the house at once. A bow made of light, the sky torn, something very long going over; bone hands clapped, skirts, a spin; and the world stopped.
python3.11 tools/gen_guardian_sounds.py [names] [--events: only sounds.json]"""
import os

import numpy as np

from gen_god_sounds import at, hit, metal, noise, string
from gen_tale_sounds import ease
from geo_util import ASSETS, read_sounds, write_sounds
from sfx import SR, TAU, bell, bp, braam, choir, conch, crackle, drum, hp, lp, mix, norm, rattle, reverb, saw, soft, sweep_bp, sweep_lp, tt, write_ogg


def leave():
    """His soul, out of him: a breath in that does not stop, and a bell a long way down."""
    n = 3.4
    t = tt(n)
    f = np.interp(t, (0, 1.2, n), (300, 1700, 2600))
    air = sweep_bp(noise(n, 11), f, .35) * np.interp(t, (0, .9, 1.5, n), (0, 1, .5, 0))
    return reverb(mix(air * 1.1, choir([392, 587.3], n, 'oo', 2, .8, 12) * .55 * np.interp(t, (0, 1, n), (0, 1, 0)), at(bell(196, 2.4, 13) * .35, .2)), sec=3.2, wet=.5, pre=.04, dark=3400, seed=11)


def dark():
    """Every light there is, drawn in: a wind that runs backwards and shuts."""
    n = 1.15
    t = tt(n)
    k = (t / .78) ** 2.4 * (t < .78)
    y = sweep_bp(noise(n, 20), np.interp(t, (0, .78, n), (260, 5200, 5200)), .7) * k * 1.4 + lp(saw(np.cumsum(np.interp(t, (0, .78, n), (55, 220, 220))) / SR), 900) * k * .5
    return mix(y, at(drum(34, .36, .6, 21), .77, .9))


def valve(modes, sec, seed, slack=.016):
    """One shut of a valve, heard through a chest: a few low notes of the wall of it, struck together and dead almost at once, a little sharp as they start; a dull knock of
    noise in front; and the second leaf of it, a hair later."""
    r = np.random.default_rng(seed)
    t = tt(sec)
    hit = np.zeros_like(t)
    for f, a, d in modes:
        run = f * (1 + .30 * np.exp(-t / .018)) * r.uniform(.97, 1.03)
        hit += a * np.sin(TAU * np.cumsum(run) / SR + r.uniform(0, .5)) * np.exp(-t / d) * np.clip(t / .006, 0, 1)
    hit += .45 * lp(noise(sec, seed + 1), 210, 4) * np.exp(-t / .022) * np.clip(t / .004, 0, 1)
    return mix(hit, at(hit, slack * r.uniform(.8, 1.3), .5), length=len(t))


def heart(n=0):
    """His, from the inside (the user, 2026-12-24: "redo the heartbeat sound"; the first was two drums in a hall: they ran into each other and rang on under the next beat).
    Lub: long, low and full. Dub: a third of a second on, shorter, tighter, a little higher. Nothing between them but the blood going by. Close, dry and muffled: no slap on
    it and no room round it. Most of it between 60 and 200 Hz, where any speaker has it, with the weight of it under that."""
    r = np.random.default_rng(400 + n)
    t = tt(.95)
    lub = valve([(46, .8, .075), (68, 1.0, .070), (97, .75, .050), (141, .42, .034), (188, .2, .022)], .5, 410 + 10 * n, .022)
    dub = valve([(60, .5, .050), (88, .9, .046), (126, .62, .034), (176, .34, .024), (232, .14, .016)], .4, 415 + 10 * n, .014)
    gap = .305 + r.uniform(-.008, .008)
    blood = bp(noise(.95, 420 + 10 * n), 70, 260) * (np.exp(-((t - .17) / .055) ** 2) + .55 * np.exp(-((t - gap - .2) / .08) ** 2))
    y = mix(lub, at(dub, gap, .80 + r.uniform(-.05, .05)), .16 * blood, length=len(t))
    # the chest: it rings a little at a hundred, and lets nothing sharp out
    y = lp(y + .5 * bp(y, 80, 130), 330, 4)
    return hp(soft(y, 1.7), 28) * np.interp(t, (0, .002, .75, .95), (0, 1, 1, 0))


def gather():
    """Light, coming from a long way off: threads of air that sing as they go by, one side and the other, more and more of them, and a chord under them that opens."""
    n = 6.2
    t = tt(n)
    parts = []
    for i in range(22):
        at0 = 4.6 * (i / 22) ** .62
        q = tt(1.5)
        f = 420 * 2 ** ((i * 7 % 12) / 12) * (1 + .5 * (i % 3))
        run = np.interp(q, (0, .7, 1.5), (f * .8, f * 1.7, f * 1.25))
        env = np.sin(np.clip(q / 1.5, 0, 1) * np.pi) ** 2
        parts.append(at(mix(sweep_bp(noise(1.5, 50 + i), run * 2, .18) * .9, np.sin(TAU * np.cumsum(run) / SR) * .12) * env, at0, .35 + .5 * i / 22))
    under = choir([110, 164.8, 220, 246.9, 329.6], n - .2, 'oo', 3, 3.4, 51) * .5
    return reverb(mix(*parts, under, length=len(t)) * np.interp(t, (0, .2, 4.8, n), (0, 1, 1, 0)), sec=3.4, wet=.45, pre=.04, dark=4600, seed=50)


def eyes():
    """One, and the other."""
    def lamp(f, s):
        t = tt(2.6)
        return (np.sin(TAU * f * t) + .5 * np.sin(TAU * f * 1.503 * t) + .22 * np.sin(TAU * f * 2.76 * t)) * np.exp(-t * 1.5) * np.clip(t / .012, 0, 1) * .5 + hit(2.6, 30, s, 1800, 7000) * .5
    return reverb(mix(lamp(146.8, 70), at(lamp(155.6, 71), .13, .9), .8 * drum(36, 1.6, .5, 72)), sec=3.4, wet=.42, pre=.05, dark=2600, seed=70)


def slow(sec, hz, seed):
    """0..1, wandering, {hz} times a second or so."""
    n = max(4, int(sec * hz) + 3)
    k = np.random.default_rng(seed).uniform(0, 1, n)
    return np.interp(tt(sec) * hz, np.arange(n), k)


def fire(sec, seed, snaps=26, roar=1.0):
    """Wood burning, close: the flames lapping (a low flutter of air), the hiss of it coming and going, and the crackle: hundreds of tiny snaps, each with a pitch of its own, in
    flurries, with a few that really crack."""
    r = np.random.default_rng(seed)
    t = tt(sec)
    lap = np.clip(bp(noise(sec, seed + 1), 24, 46, 1) * 9, -1, 1)
    low = lp(noise(sec, seed + 2), 150, 2) * 2.2
    flames = (lp(lap, 260, 2) * .55 + low * (.4 + .6 * slow(sec, 7, seed + 3))) * (.55 + .45 * slow(sec, 3, seed + 4))
    breath = bp(noise(sec, seed + 5), 250, 1300, 1) * slow(sec, 9, seed + 6) ** 2 * .8
    hiss = hp(noise(sec, seed + 7), 2600) * slow(sec, 5, seed + 8) ** 4 * .09
    y = (flames * 1.0 + breath * .9) * roar + hiss
    busy = slow(sec, 2.5, seed + 9)
    for _ in range(int(sec * snaps)):
        x = r.uniform(0, sec - .08)
        if r.uniform() > .25 + .75 * busy[int(x * SR)]:
            continue
        big = r.uniform() < .10
        n, f = int(SR * (r.uniform(.012, .035) if big else r.uniform(.002, .010))), r.uniform(500, 1700) if big else r.uniform(1100, 5200)
        q = np.arange(n) / SR
        snap = (r.normal(0, 1, n) * .7 + np.sin(TAU * f * q) * .9) * np.exp(-q / (n / SR / 4.5))
        j = int(x * SR)
        y[j:j + n] += snap * (r.uniform(.8, 1.35) if big else r.uniform(.12, .55))
    return y


def petals():
    """The flowers, burnt into the dark (GuardianScene.petal: it starts at p4.petals + 3 ticks and is round in 41): it strikes; a spark runs, sizzling, and every petal it comes to catches
    with a puff and a snap; and what is burning goes on burning, under him, until there is no more dark."""
    sec = 7.4
    t = tt(sec)
    strike = mix(sweep_bp(noise(.5, 200), np.interp(tt(.5), (0, .05, .5), (900, 3800, 1500)), .9) * np.exp(-tt(.5) * 9) * 1.3, crackle(int(.3 * SR), 90, 1.1, 201, 2000) * np.exp(-tt(.3)[:int(.3 * SR)] * 9))
    run = bp(noise(sec, 202), 2800, 7600) * (.4 + .6 * slow(sec, 34, 203)) * np.interp(t, (0, .15, .25, 2.05, 2.3, sec), (0, 0, .55, .75, 0, 0))
    catches = []
    for i in range(24):
        x = (3 + 41 * (i / 24) ** .85) / 20
        puff = bp(noise(.22, 210 + i), 160, 900, 1) * np.clip(tt(.22) / .012, 0, 1) * np.exp(-tt(.22) * 17)
        crack = crackle(int(.09 * SR), 80, .9, 240 + i, 1300) * np.exp(-np.arange(int(.09 * SR)) / SR * 22)
        catches.append(at(mix(puff * 1.5, crack), x, .55 + .45 * i / 24))
    burn = fire(sec, 204, 34) * np.interp(t, (0, .15, 2.2, 2.7, 3.0, 3.8, 4.1, 6.7, sec), (0, .15, .95, .7, 1, .7, .42, .36, 0))
    return soft(mix(at(strike, .12, .8), run * .34, *catches, burn * 1.0, length=len(t)), 1.5) * np.interp(t, (0, .01, sec - .5, sec), (0, 1, 1, 0))


def flare():
    """His eyes: the fire takes a breath, and goes up; it lets go of the wall of the room, and falls back to burning."""
    sec = 2.6
    t = tt(sec)
    k = np.interp(t, (0, .10, .22, .34, .8, sec), (0, .25, .12, 1, .35, 0))
    whoosh = sweep_bp(noise(sec, 260), np.interp(t, (0, .22, .36, .9, sec), (240, 200, 950, 420, 220)), .9) * k * 1.7
    under = lp(noise(sec, 261), 130, 2) * 3.2 * np.interp(t, (0, .2, .34, 1.1, sec), (0, .1, 1, .3, 0)) * (.6 + .4 * slow(sec, 11, 262))
    return soft(mix(whoosh, under, at(drum(46, .5, .5, 263), .25, .7), fire(sec, 264, 60, .5) * np.interp(t, (0, .25, .36, 1.2, sec), (0, .1, 1.1, .5, 0)), length=len(t)), 1.7) * np.interp(t, (0, .01, 2.1, sec), (0, 1, 1, 0))


def lights():
    """The house: every bank of lamps on one switch, fire up out of a hundred bowls, brass from the bottom of the world."""
    n = 5.0
    t = tt(n)
    banks = mix(*(at(mix(metal(.7, ((61, 1), (122, .7), (187, .5), (331, .4)), 80 + i, 8), hit(.12, 40, 81 + i, 300, 4200)), .0 + .035 * i, 1 - .1 * i) for i in range(6)))
    fire = sweep_bp(noise(n, 90), np.interp(t, (0, .25, 1.6, n), (300, 1500, 700, 380)), 1.1) * np.interp(t, (0, .06, .9, n), (0, 1.3, .35, 0))
    return reverb(soft(mix(banks * 1.1, fire, braam([36.7, 55, 73.4, 110, 146.8], 4.2, (300, 3000, 420), 91) * .9, 1.4 * drum(32, 2.0, 1.0, 92), choir([293.7, 370, 440, 587.3], 4.4, 'ah', 3, .25, 93) * .5
                           * np.interp(tt(4.4), (0, .2, 2.4, 4.4), (0, 1, .7, 0))), 1.6), sec=3.4, wet=.34, pre=.03, dark=4200, seed=90)


def bow():
    """Out of nothing, into his fist: a string of light tightened till it sings."""
    n = 1.8
    t = tt(n)
    f = np.interp(t, (0, .42, n), (110, 440, 440))
    ring = np.sin(TAU * np.cumsum(f) / SR) * np.interp(t, (0, .4, .46, n), (0, .7, .5, 0)) + .4 * np.sin(TAU * np.cumsum(f * 2.01) / SR) * np.interp(t, (0, .4, n), (0, .5, 0))
    return reverb(mix(ring, sweep_bp(noise(n, 110), f * 5, .5) * np.interp(t, (0, .38, .6, n), (0, 1, .2, 0)), at(mix(metal(.8, ((220, .8), (331, .6), (587, .4)), 111, 5), drum(60, .4, 1, 112)), .4)), sec=2.2, wet=.3, pre=.02, dark=5200, seed=110)


def draw():
    """The wood of it, and what it is made of, taking the strain."""
    n = 1.75
    t = tt(n)
    creak = mix(*(at(hit(.045, 85, 120 + i, 380 + 30 * i, 1900 + 60 * i), .04 + .098 * i + .02 * (i % 3), .4 + .035 * i) for i in range(16)))
    hum = lp(saw(np.cumsum(np.interp(t, (0, n), (73.4, 146.8))) / SR), 700) * ease(t, 0, n) * .5
    return mix(creak * 1.2, hum, sweep_bp(noise(n, 121), np.interp(t, (0, n), (700, 3400)), .4) * ease(t, .3, n) * .5) * np.clip((n - t) / .03, 0, 1)


def loose():
    n = 1.6
    t = tt(n)
    return reverb(mix(string(98, 1.2, 130, .8) * 1.1, sweep_bp(noise(n, 131), np.interp(t, (0, .05, .6, n), (900, 6400, 1800, 600)), .7) * np.exp(-t * 3.2) * 1.8, drum(64, .4, 1, 132)), sec=2.6, wet=.3, pre=.02, dark=5200, seed=130)


def quaking(n, seed, env, low=34):
    """The ground, going: a floor of it you feel, the body of it where any speaker has it (60 to 260 Hz), in lurches; and everything loose on it."""
    t = tt(n)
    k = np.interp(t, *env)
    lurch = .55 + .45 * np.clip(lp(noise(n, seed), 7, 2) * 14, -1, 1)
    body = bp(noise(n, seed + 1), 58, 260, 3) * 2.6 * lurch + lp(noise(n, seed + 2), 55, 3) * 3.0
    drone = lp(saw(np.cumsum(low * (1 + .03 * np.sin(TAU * .37 * t))) / SR) + saw(np.cumsum(np.full(len(t), low * 1.51)) / SR), 240) * .55
    loose_ = rattle(n, 38, seed + 3, 500, 3400) * .45 * lurch
    return mix(body, drone, loose_) * k


def struck():
    """The moon has been hit (the user: "when he shoots the moon it should shake and make a sound"): a crack across the whole sky, the weight of it a moment behind, the moon ringing like the
    bell it is, pieces of it coming down, and the ground."""
    n = 6.5
    crack = mix(hit(.35, 16, 142, 700, 7000) * 1.6, at(hit(.5, 9, 143, 250, 2600) * 1.3, .03), at(hit(.4, 12, 144, 500, 4200) * .7, .12))
    boom = mix(drum(38, 2.6, 1.0, 141) * 1.7, drum(76, 1.1, 1.0, 145) * 1.0, hit(2.4, 2.4, 146, 55, 420) * 1.6)
    ring = mix(bell(65.4, 6.0, 140, 1.3), bell(98, 5.0, 147, 1.0) * .5)
    return reverb(soft(mix(crack, at(boom, .05), at(ring * 1.0, .04), at(quaking(3.2, 148, ((0, .1, 1.2, 3.2), (0, 1, .6, 0))) * .7, .1), at(crackle(int(SR * 2.6), 26, .8, 149), .35), length=int(SR * n)), 1.7), sec=4.6, wet=.34, pre=.05, dark=3000, seed=140)


def growl():
    """There is somebody in there: a breath let out, as long as a street, with a throat in it."""
    n = 3.4
    t = tt(n)
    k = np.interp(t, (0, .5, 1.4, 2.4, n), (0, .8, 1, .5, 0))
    ph = np.cumsum(np.interp(t, (0, 1.2, n), (41, 47, 33)) * (1 + .03 * lp(noise(n, 601), 20) * 9)) / SR
    flap = np.clip(np.sin(TAU * np.cumsum(np.interp(t, (0, 1.2, n), (17, 22, 11))) / SR), 0, 1) ** .7
    throat = soft(lp(saw(ph) + .8 * saw(ph * 2.01) + .5 * saw(ph * 3.0), 900) * (.25 + .75 * flap), 2.4)
    return reverb(mix(throat * k * 1.1, bp(noise(n, 602), 180, 1300) * k * (.3 + .7 * flap) * .8), sec=3.6, wet=.4, pre=.08, dark=1900, seed=600)


def rumble():
    """He has called it, and the ground answers: from nothing, till everything that hangs in the house is rattling on its chain."""
    n = 5.2
    t = tt(n)
    metal_ = mix(*(at(metal(.5, ((410 + 90 * (i % 5), .5), (930 + 130 * (i % 4), .4)), 620 + i, 9) * (.15 + .03 * i), .5 + .17 * i) for i in range(20)))
    return reverb(soft(mix(quaking(n, 610, ((0, 1.6, 2.6, 4.0, n), (0, .75, 1, .7, 0))) * 1.3, metal_[:int(SR * n)] * .7 * np.interp(np.arange(min(len(metal_), int(SR * n))) / SR, (0, 3.6, n), (1, 1, 0))), 1.7), sec=3.0, wet=.25, pre=.04, dark=2600, seed=611)


def emerge():
    """It comes out: scales as big as doors dragged over the moon's teeth, one after another; what it breaks off on the way; and one note under it, that climbs."""
    n = 3.3
    t = tt(n)
    k = np.interp(t, (0, .4, 2.0, 2.4, n), (0, .8, 1, .25, 0))
    grip = np.clip(np.sin(TAU * np.cumsum(np.interp(t, (0, 2.2, n), (3.2, 6.5, 3))) / SR), 0, 1) ** .5
    drag = mix(bp(noise(n, 621), 130, 1100) * 1.7 * (.25 + .75 * grip), bp(noise(n, 622), 1100, 4200) * .5 * grip, rattle(n, 70, 623, 700, 4200) * .5)
    under = lp(saw(np.cumsum(np.interp(t, (0, 2.3, n), (36.7, 73.4, 73.4))) / SR) + saw(np.cumsum(np.interp(t, (0, 2.3, n), (37.1, 74.3, 74.3))) / SR), 420) * np.interp(t, (0, 1.2, 2.3, n), (0, .4, .9, 0))
    return reverb(soft(mix(drag * k, under, *(at(hit(.4, 11, 630 + i, 260, 3000) * (.5 + .1 * i), .35 + .42 * i) for i in range(5))), 1.5), sec=3.6, wet=.35, pre=.05, dark=2700, seed=620)


def launch():
    """And it goes: the air shuts behind it."""
    n = 4.6
    t = tt(n)
    k = np.exp(-((t - .75) / .55) ** 2) + .45 * np.exp(-((t - 1.9) / .9) ** 2)
    wind = sweep_bp(noise(n, 641), np.interp(t, (0, .75, 2.4, n), (300, 2300, 700, 260)), .9) * k * 1.8
    beat = lp(noise(n, 642), 150) * (.55 + .45 * np.sin(TAU * 4.2 * t)) * k * 6
    return reverb(soft(mix(at(drum(41, 1.6, 1.0, 640), .02, 1.2), wind, beat, rattle(n, 110, 643, 800, 4600) * k * .7), 1.6), sec=3.0, wet=.28, pre=.03, dark=2900, seed=640)


def burst():
    """The other one does not wait: the moon's mouth broken open from the inside."""
    crack = mix(hit(.5, 11, 651, 300, 5200) * 1.6, at(hit(.6, 8, 652, 160, 1800) * 1.4, .05), at(hit(.4, 12, 653, 500, 4600) * .8, .16))
    return reverb(soft(mix(crack, at(drum(36, 2.2, 1.0, 650) * 1.6, .02), at(quaking(2.6, 654, ((0, .1, 1.0, 2.6), (0, 1, .5, 0))) * .8, .04), at(crackle(int(SR * 2.2), 34, .9, 655), .2)), 1.8), sec=3.8, wet=.32, pre=.04, dark=3000, seed=650)


def teeth():
    """The moon's: they come apart. Stone off stone, as big as a town."""
    n = 1.6
    t = tt(n)
    crack = mix(hit(.5, 9, 401, 300, 3200) * 1.1, at(hit(.4, 14, 402, 500, 4800) * .6, .05), at(hit(.5, 10, 403, 240, 2200) * .8, .13))
    return reverb(soft(mix(crack, drum(36, 1.5, .9, 404), bp(noise(n, 405), 120, 700) * np.interp(t, (0, .08, .7, n), (0, .5, .12, 0))), 1.5), sec=4.2, wet=.45, pre=.07, dark=2400, seed=400)


def jaw():
    """And its jaw goes down: a millstone that catches and gives, catches and gives, and stops."""
    n = 3.6
    t = tt(n)
    k = np.interp(t, (0, .25, 2.3, 2.75, 3.0, n), (0, .7, 1, 1, 0, 0))
    grip = .35 + .65 * np.clip(np.sin(TAU * (7 * t + 1.4 * np.sin(TAU * .9 * t))), 0, 1) ** .6
    grind = bp(noise(n, 411), 90, 900) * 1.5 + bp(noise(n, 412), 900, 2600) * .35
    low = lp(saw(np.cumsum(np.interp(t, (0, 2.7, n), (31, 23, 22))) / SR), 150) * 1.1
    grit = rattle(n, 44, 413, 700, 3600) * .5
    return reverb(soft(mix((grind * grip + low + grit * grip) * k, at(drum(33, 1.2, 1.0, 414), 2.72)), 1.6), sec=4.0, wet=.35, pre=.06, dark=2300, seed=410)


def solo():
    """The man who leads his band, on his own: eight beats of it, D minor, two notes to the beat (tools/gen_band_anims.py: solo), up to where the brass comes in (its last chord is an A)."""
    from gen_god_sounds import string
    half = 11.3778 / 24 / 2
    line = [69, 74, 72, 70, 69, 67, 65, 64, 62, 65, 69, 74, 73, 76, 79, 81]
    under = {0: (50, 57), 4: (43, 55), 8: (46, 58), 12: (45, 57), 14: (45,)}
    hz = lambda m: 440 * 2 ** ((m - 69) / 12)
    out = []
    for i, m in enumerate(line):
        out.append(at(string(hz(m), 1.5, 500 + i, .75, .012 if i % 4 == 0 else 0) * (.62 + .22 * (i % 4 == 0) + .03 * max(0, i - 8)), i * half))
        for j, b in enumerate(under.get(i, ())):
            out.append(at(string(hz(b), 2.6, 540 + i + j, .4) * .5, i * half + j * .014))
    y = mix(*out)[:int(SR * (16 * half + .5))]
    y *= np.interp(np.arange(len(y)) / SR, (0, 16 * half - .02, 16 * half + .3), (1, 1, 0))
    return reverb(y * .8, sec=2.4, wet=.22, pre=.03, dark=4600, seed=500)


def death():
    return sweep_bp(noise(2.0, 152), np.interp(tt(2.0), (0, .6, 2), (500, 1300, 420)), .25) * np.interp(tt(2.0), (0, .4, 2), (0, 1, 0))


def over():
    """Something as long as a street, going over your hat."""
    n = 4.4
    t = tt(n)
    k = np.exp(-((t - 1.7) / .95) ** 2)
    wind = sweep_bp(noise(n, 160), 260 + 900 * k, .9) * (.12 + k) * 1.5
    scales = rattle(n, 90, 161, 900, 4200) * k * .7
    wing = lp(noise(n, 162), 160) * (.6 + .4 * np.sin(TAU * 3.1 * t)) * k * 5
    return reverb(soft(mix(wind, scales, wing, lp(saw(np.cumsum(np.interp(t, (0, 1.7, n), (52, 46, 34))) / SR), 170) * k * .8), 1.3), sec=2.6, wet=.25, pre=.03, dark=2600, seed=160)


ROAR = os.path.join(os.path.dirname(os.path.abspath(__file__)), 'src/serpents/roar.mp3')          # the user's (2026-12-24: "use these for the serpent roars"); gitignored: what is built stays


def dragon(rate=1.0, low=0.0):
    """The user's roar, slowed down to {rate} of itself (as far down in pitch); {low}: how much of itself an octave under is behind it."""
    import librosa
    y = librosa.load(ROAR, sr=SR, mono=True)[0]
    y = y[int(.07 * SR):]
    slow_ = lambda k: np.interp(np.arange(0, len(y) - 1, k), np.arange(len(y)), y)
    out = slow_(rate)
    if low:
        out = mix(out, lp(slow_(rate * .5), 900)[:len(out)] * low * np.interp(np.arange(len(out)) / len(out), (0, .8, 1), (1, 1, 0)))
    return out


def roar(rate, low, s):
    """One of them says so: the recording, all of it, and the bowl giving it back."""
    def one():
        from gen_p4_sounds import loud
        # (2026-12-25, the user: "very quiet": pushed as far as it goes, and the weight of it an octave up, where a speaker has it)
        y = norm(dragon(rate, low))
        return loud(reverb(soft(y + .5 * norm(bp(np.abs(lp(y, 160)), 60, 320)), 2.4), sec=3.2, wet=.20, pre=.09, dark=3400, seed=s), -8.0)
    return one


def snarl():
    """In its throat, behind its teeth, all the while it looks at you: the same animal, a long way down, coming in breaths."""
    y = lp(dragon(.42, .5), 1500)
    y = y[int(.6 * SR):int(2.3 * SR)]
    t = np.arange(len(y)) / SR
    flap = .35 + .65 * np.clip(np.sin(TAU * np.cumsum(np.interp(t, (0, 1.7), (15, 25))) / SR), 0, 1) ** .7
    return reverb(soft(norm(y * flap * np.interp(t, (0, .3, .7, .9, 1.6, 1.7), (0, .8, .55, .85, 1, 0))), 2.0), sec=1.0, wet=.16, pre=.03, dark=1800, seed=870)


def snap():
    """Its jaws, shut on nothing: bone on bone, as big as gates."""
    return reverb(soft(mix(hit(.12, 60, 880, 500, 5200) * 1.5, at(hit(.4, 13, 881, 130, 1500) * 1.4, .008), drum(48, .8, 1.0, 882) * 1.5, at(rattle(.3, 40, 883, 1500, 6000) * .5, .02)), 1.8), sec=2.0, wet=.28, pre=.05, dark=3200, seed=880)


def sky():
    """Its mouth stands open, and the whole sky blows through it: three horns of stone, one under another, and everything there is to breathe going in."""
    n = 2.6
    t = tt(n)
    horns = mix(conch(55, 2.4, 700, 3.5) * 1.1, at(conch(82.4, 2.2, 701, 4), .10, .8), at(conch(110, 2.0, 702, 4.5), .22, .6))
    air = sweep_bp(noise(n, 703), np.interp(t, (0, 1.6, n), (900, 260, 180)), .8) * np.interp(t, (0, .5, 1.7, n), (0, 1, .5, 0)) * 1.4
    return reverb(soft(mix(horns, air, choir([55, 82.4, 98], n, 'oo', 3, 1.0, 704) * .7, drum(33, 2.0, .7, 705) * 1.1), 1.6), sec=4.6, wet=.42, pre=.07, dark=2200, seed=700)


def climb():
    """All the while it comes out (45 ticks, out1 to its roar): war drums, slow, and then not; voices going up with it; and a breath of nothing before it opens its mouth."""
    n = 2.25
    t = tt(n)
    parts, x, gap, i = [], .0, .42, 0
    while x < 1.98:
        parts.append(at(mix(drum(52 + 3 * (i % 2), .8, 1.0, 710 + i), drum(98, .4, 1.0, 730 + i) * .5), x, .5 + .28 * x))
        x, gap, i = x + gap, max(.085, gap * .82), i + 1
    f = np.interp(t, (0, 2.1, n), (55, 220, 220))
    up = lp(saw(np.cumsum(f) / SR) + saw(np.cumsum(f * 1.503) / SR), 1500) * .4 + sweep_bp(noise(n, 740), f * 14, .5) * .7
    voices = choir([110, 116.5, 164.8, 220], n, 'ah', 3, 1.6, 741) * .8
    return soft(mix(*parts, (up + voices) * (t / 2.1) ** 1.8, length=len(t)), 1.6) * np.interp(t, (0, 2.06, 2.12, n), (1, 1, 0, 0))


def call(root, s, more):
    """Under a god's voice, what a god's voice does: the sky cracks, the biggest gong in the world, brass from the bottom of it and every conch of the temples."""
    def one():
        n = 5.0
        chord = [root, root * 1.5, root * 2, root * 3, root * 4 * more]
        crack = mix(hit(.5, 11, s, 260, 6000) * 1.3, at(hit(.7, 6, s + 1, 120, 1500) * 1.2, .06), at(hit(1.6, 2.2, s + 2, 50, 420) * 1.3, .16))
        horns = mix(conch(root * 4, 2.8, s + 3) * .5, at(conch(root * 6, 2.5, s + 4) * .4, .12), at(conch(root * 8 * more, 2.2, s + 5) * .3, .24))
        return reverb(soft(mix(crack, braam(chord, 4.4, (240, 3000, 420), s + 6, 1.2) * 1.5, drum(35, 2.4, 1.0, s + 7) * 1.6, bell(root * 2, n, s + 8, 1.2) * .5, horns,
                               choir([root * 4, root * 6, root * 8 * more], 3.4, 'ah', 3, .2, s + 9) * .6 * np.interp(tt(3.4), (0, .15, 1.6, 3.4), (0, 1, .6, 0))), 1.9), sec=4.4, wet=.34, pre=.05, dark=3600, seed=s)
    return one


def drawn():
    """The other one, coming up behind the moon's teeth (18 ticks, and then guardian.burst): everything goes in, faster and faster, and there is a knock on the inside of it."""
    n = .92
    t = tt(n)
    k = (t / .9) ** 2.6 * (t < .9)
    y = sweep_bp(noise(n, 760), np.interp(t, (0, .9, n), (180, 4200, 4200)), .8) * k * 1.5 + lp(saw(np.cumsum(np.interp(t, (0, .9, n), (44, 176, 176))) / SR), 1100) * k * .7
    return mix(y, *(at(drum(44 + 4 * i, .5, 1.0, 761 + i) * (.6 + .2 * i), x) for i, x in enumerate((.06, .34, .56, .72))), length=len(t))


def debris():
    """Teeth of the moon, and pieces of it as big as houses, coming down behind the stands: one, and another, and a lot of them."""
    n = 2.4
    r = np.random.default_rng(770)
    falls = [at(mix(drum(r.uniform(38, 62), .9, 1.0, 771 + i), hit(.35, 13, 790 + i, 140, 1900) * .9, rattle(.5, 40, 810 + i, 500, 3200) * .5), .05 + 1.35 * (i / 9) ** .8 + r.uniform(0, .06), r.uniform(.5, 1.0)) for i in range(9)]
    return reverb(soft(mix(*falls, length=int(SR * n)), 1.6), sec=2.6, wet=.33, pre=.09, dark=2400, seed=770)


def clap():
    """Bone on bone, twice, a beat of his last song apart (p4.clap, p4.rise); the bowl gives it back."""
    c = mix(hit(.06, 90, 180, 900, 6200) * 1.5, hit(.10, 60, 181, 300, 1700), metal(.12, ((640, .5), (1010, .4)), 182, 26))
    return reverb(mix(c, at(c, .50, 1.05)), sec=1.6, wet=.25, pre=.07, dark=3600, seed=180)


def girls():
    """Up out of the floor, shaking it off: skirts, bells on their ankles, a shaker on the beat already."""
    n = 2.4
    skirt = mix(*(at(bp(noise(.32, 190 + i), 700, 4600) * np.sin(np.pi * np.clip(tt(.32) / .32, 0, 1)), .12 + .22 * i + .05 * (i % 2), .8) for i in range(8)))
    shake = mix(*(at(hit(.07, 55, 200 + i, 4200, 11000), .5 + .2315 * i, .5 if i % 2 else .8) for i in range(8)))
    return reverb(mix(skirt * .9, shake, at(rattle(1.2, 22, 210), .1, .5), choir([440, 554.4, 659.3], n, 'ah', 2, .5, 211) * .35 * np.interp(tt(n), (0, .6, n), (0, 1, 0))), sec=2.2, wet=.3, pre=.03, dark=4800, seed=190)


def spin():
    n = 1.9
    t = tt(n)
    k = .5 + .5 * np.sin(TAU * (1.2 * t + .55 * t * t) - 1.2)
    return reverb(bp(noise(n, 220), 600, 5200) * k * np.interp(t, (0, .2, 1.4, n), (0, 1, .9, 0)) * 1.2 + rattle(n, 26, 221, 2800, 9000) * k * .4, sec=1.2, wet=.2, pre=.02, dark=4200, seed=220)


def glint():
    t = tt(1.5)
    f = np.interp(t, (0, .07, 1.5), (2600, 4186, 4186))
    return reverb((np.sin(TAU * np.cumsum(f) / SR) + .5 * np.sin(TAU * np.cumsum(f * 1.498) / SR)) * np.exp(-t * 5.5) * np.clip(t / .004, 0, 1) * .6, sec=1.8, wet=.35, pre=.02, dark=9000, seed=240)


MADE = {k: globals()[k] for k in ('leave', 'dark', 'gather', 'eyes', 'petals', 'flare', 'lights', 'bow', 'draw', 'loose', 'struck', 'growl', 'rumble', 'emerge', 'launch', 'burst', 'teeth', 'jaw', 'solo', 'over', 'clap', 'girls', 'spin', 'glint')}
MADE.update(sky=sky, climb=climb, call1=call(36.7, 820, 1.0), call2=call(29.1, 840, 1.189), drawn=drawn, debris=debris)
MADE.update(snap=snap)
if os.path.exists(ROAR):
    MADE.update(roar1=roar(.94, .25, 170), roar2=roar(.74, .55, 175), snarl=snarl)


def weigh(make):
    """The big ones, where they can be heard: what is under sixty hertz is most of what they are made of and nobody's speakers have it. It is taken down, the octave over it (which says the
    same to an ear) is brought up in its place, and all of it is pushed."""
    def one():
        y = make()
        low = lp(y, 75, 2)
        up = bp(np.abs(low) * 2 - np.mean(np.abs(low)) * 2, 70, 320, 2)
        return soft(norm(mix(hp(y, 62, 2), up * 1.5)), 2.6)
    return one


BIG = ('sky', 'call1', 'call2', 'debris', 'struck', 'growl', 'rumble', 'emerge', 'burst', 'jaw', 'teeth', 'over')
MADE.update({k: weigh(MADE[k]) for k in BIG})
# what the serpents come out to: boss.cine_serpent_<name>, as loud as they are made (client/SoundMix halves every other effect), and heard at the moon, where the camera is with them, a hundred
# and seventy blocks from the sand (at 128 their roars were not in the picture at all)
SERPENT = ('sky', 'climb', 'call1', 'call2', 'drawn', 'debris', 'snarl', 'snap', 'emerge', 'launch', 'burst', 'over', 'roar1', 'roar2')
MOON = 512
HEARTS = 4                 # (no two beats of it quite the same)


def main():
    s = read_sounds()
    os.makedirs(os.path.join(ASSETS, 'sounds/guardian'), exist_ok=True)
    import sys
    only = [a for a in sys.argv[1:] if a != '--events']
    for name, make in MADE.items():
        if only and name not in only:
            continue
        if '--events' not in sys.argv:
            write_ogg(os.path.join(ASSETS, 'sounds/guardian/%s.ogg' % name), make(), 0.9)
        entry = lambda reach: {'category': 'neutral', 'sounds': [{'name': 'papon:guardian/' + name, 'attenuation_distance': reach}]}
        if name in SERPENT:
            s['boss.cine_serpent_' + name] = entry(MOON)
        if name not in SERPENT[:8]:
            # (the fire: as loud as it is made)
            s[('boss.cine_' if name in ('petals', 'flare') else 'guardian.') + name] = entry(MOON if name in ('struck', 'growl', 'rumble', 'teeth', 'jaw') else 256 if name in ('roar1', 'roar2') else 128 if name in ('lights', 'emerge', 'launch', 'burst', 'over') else 64)
    for old in ('stop', 'nod', 'blow', 'tear', 'petals', 'flare', 'crack1', 'crack2', 'crack3'):          # (the crust: gone)
        s.pop('guardian.' + old, None)
    if '--events' not in sys.argv and (not only or 'heart' in only):
        for n in range(HEARTS):
            write_ogg(os.path.join(ASSETS, 'sounds/guardian/heart%d.ogg' % (n + 1)), heart(n), 0.95)
    s['guardian.heart'] = {'category': 'neutral', 'sounds': [{'name': 'papon:guardian/heart%d' % (n + 1), 'attenuation_distance': 64} for n in range(HEARTS)]}
    # the stands, heard from wherever the camera is (crowd.* carry sixteen blocks)
    s['guardian.house'] = {'category': 'neutral', 'sounds': [{'name': 'papon:crowd/roar_rec_' + c, 'attenuation_distance': 128} for c in 'abc']}
    s['guardian.breath'] = {'category': 'neutral', 'sounds': [{'name': 'papon:crowd/gasp', 'attenuation_distance': 128}]}
    write_sounds(s)
    print(len(MADE), 'sounds')


if __name__ == '__main__':
    main()
