#!/usr/bin/env python3
"""The fight's clips made to act: the ending's acting pass (tools/acting.py) for the boss, the vendor, the band and the muchachas, run by their generators
as they write (gen_boss_anims, gen_npc_anims, gen_band_anims, gen_salsa). First their stretched arms, which grew and shrank over whole
seconds between two keys ("rubber arms"): an arm now lengthens only in the move that reaches, and never past what reads as an arm.
Clips with both hands on a thing (HELD) keep their hands: only the body, the hair and the hat act there.
Arms out of the body and feet out of the floor are not done here: client/BodyGuard does both every frame, in the game and the simulator alike."""
import math, os, re
import acting

LONG, OVER = 1.45, 0.3          # a reach longer than this keeps this much of the rest
REACH = 0.4                     # s: how long an arm takes to lengthen
ARMS = {'body': 'torso', 'arm_r': 'torso', 'arm_l': 'torso'}


def rig(hang=(), arms=True, legs=()):
    role = {b: 'hang' for b in hang}
    if arms: role.update(arm_r='arm', arm_l='arm')
    return {'parent': dict({b: 'torso' for b in hang}, **ARMS), 'role': role, 'lead': ['torso', 'arm_r', 'arm_l'] if arms else ['torso'], 'arms': ('arm_r', 'arm_l')}


KINDS = {
    # (nothing keys his body's rotation: BossModel puts it to rest every frame for the groove and BossFace)
    'papon_boss': dict(hang=('hair', 'wisps'), prefix='animation.papon_boss.', clips=lambda c: c.startswith(('p2_', 'p3_', 'p4_')) or c in ('chug', 'roar', 'leap_out', 'd_rage', 'd_rage_end'),
                       held={'p3_snatch', 'p3_blackout', 'p3_serenade', 'p3_ascend', 'p3_power', 'p3_verdict', 'p3_toss', 'p3_carry', 'p3_carry_hold', 'p4_bow', 'chug', 'p4_ignis'}),
    'papon_npc': dict(hang=('toque', 'hair', 'wisps', 'apron'), prefix='animation.papon_npc.', clips=lambda c: c.startswith('vendor_'),
                      held={'vendor_inspect', 'vendor_unmask', 'vendor_cook', 'vendor_serve', 'vendor_cooking', 'vendor_serving'}),
    'mariachi': dict(hang=('sombrero',), prefix='animation.mariachi.', clips=lambda c: not c.startswith(('play_', 'march_', 'fin_', 'count')),
                     held={'ready_guitar', 'ready_violin', 'ready_trumpet', 'ready_coro', 'grab_guitar', 'grab_violin', 'grab_trumpet', 'grab_coro', 'catch', 'bow', 'jacket', 'hat', 'shades',
                           'jacket_slow', 'hat_slow', 'jacket_floor', 'jacket_slow_floor', 'lamp_switch', 'sleep_a', 'sleep_b', 'sleep_c', 'sleep_a_floor', 'sleep_b_floor', 'sleep_c_floor'}),
    'salsa_dancer': dict(hang=('hair', 'skirt', 'skirt_2', 'earrings'), prefix='animation.salsa_dancer.', clips=lambda c: c != 'vanish', held=set()),
}
LIMIT = {'arm_r': 30.0, 'arm_l': 30.0, 'torso': 11.0}          # degrees a tick: faster, and the eye sees two poses and no move (tools/fight_bodies.py: pop)
SHOTS = {k.lower() for k in re.findall(r'SCENES\.put\("(\w+)"', open(os.path.join(os.path.dirname(os.path.abspath(__file__)), '../src/main/java/com/groid/papon/client/fight/FightTakes.java')).read())}
LATE = {'p4_prophecy', 'p4_fall', 'p4_brethren', 'p4_halfbaked'}          # his left a breath behind his right: both at once, mirrored, is a puppet
REST = {'0': {'vector': [0.0, 0.0, 0.0]}}


def _keys(ch): return sorted(((float(t), v) for t, v in ch.items()), key=lambda x: x[0])


def _put(keys): return {'%g' % round(t, 3): v for t, v in keys}


def _late(ch, end, by=0.13):
    k = _keys(ch)
    return _put([(t if i == 0 or t >= end - 0.01 else min(t + by, end - 0.005 * (len(k) - i)), v) for i, (t, v) in enumerate(k)])


def reach(bones, side, held):
    """An arm's stretch (its cube's Y scale, the hand slid to its new end) only while the arm itself moves; the longest reaches shortened."""
    rot = bones.get('arm_' + side, {}).get('rotation')
    for bone, channel in (('arm_%s_mesh' % side, 'scale'), ('hand_' + side, 'position'), ('arm_' + side, 'scale')):
        ch = bones.get(bone, {}).get(channel)
        if not ch or not rot: continue
        k, turns, out = _keys(ch), _keys(rot), []
        for i, (t, v) in enumerate(k):
            if i:
                t0, v0 = k[i - 1]
                if t - t0 > 0.75 and max(abs(a - b) for a, b in zip(v0['vector'], v['vector'])) > 0.06:
                    # the last turn of the arm that ends about here: it lengthens as it goes, held till then
                    into = [a for (a, x), (b, y) in zip(turns, turns[1:]) if t0 - 0.01 <= a and b <= t + 0.05 and max(abs(p - q) for p, q in zip(x['vector'], y['vector'])) > 12]
                    s = max(t0, min(into[-1] if into else t, t - REACH), t - 1.1)
                    if s > t0 + 0.05: out.append((s, {'vector': list(v0['vector'])}))
                    v = {'vector': v['vector'], 'easing': 'easeInOutSine'}
            out.append((t, v))
        if not held:
            for _, v in out:
                y = v['vector'][1] if channel == 'scale' else 1 - v['vector'][1] / 6.5
                if y > LONG: y = LONG + (y - LONG) * OVER
                v['vector'] = [v['vector'][0], y if channel == 'scale' else -(y - 1) * 6.5, v['vector'][2]]
        bones[bone][channel] = _put(out)


def _tip(v, torso):
    """Where a limb turned so points (down for an arm, up for the body): its way is measured there, not in angles that cancel out."""
    x, y, z = (math.radians(a) for a in v)
    a, b, c = (0.0, 1.0, 0.0) if torso else (0.0, -1.0, 0.0)
    b, c = b * math.cos(x) - c * math.sin(x), b * math.sin(x) + c * math.cos(x)
    a, c = a * math.cos(y) + c * math.sin(y), -a * math.sin(y) + c * math.cos(y)
    return a * math.cos(z) - b * math.sin(z), a * math.sin(z) + b * math.cos(z), c


def _arc(p, q): return math.degrees(2 * math.asin(min(1, math.dist(p, q) / 2)))


def raised(bones):
    """Arms thrown up lean out, not in: past his shoulders the angle that lifts a hanging arm away from him turns a raised one in over his head, and through it."""
    for s, out in (('r', -1), ('l', 1)):
        for v in bones.get('arm_' + s, {}).get('rotation', {}).values():
            x, y, z = v['vector']
            if any(not isinstance(a, (int, float)) for a in (x, y, z)) or abs(y) > 50: continue
            up = min(1, max(0, (min(abs(x), 360 - abs(x)) - 135) / 20))
            if up > 0 and z * out < 6: v['vector'] = [x, y, round(z + (out * min(12, max(6, abs(z) * 0.6)) - z) * up, 2)]


def follow(bones, name):
    """No move faster than the eye follows: a key snapped to is reached on a gentler ease, and set out for earlier (the time taken from a hold before it, or from
    the one after). The accents stay where they are."""
    for bone, limit in LIMIT.items():
        ch = bones.get(bone, {}).get('rotation')
        if not ch or any(not isinstance(x, (int, float)) for v in ch.values() for x in v['vector']): continue
        k = [[t, dict(v)] for t, v in _keys(ch)]
        def way(i, n=6):
            a, b = k[i][1]['vector'], k[i + 1][1]['vector']
            p = [_tip([x + (y - x) * j / n for x, y in zip(a, b)], bone == 'torso') for j in range(n + 1)]
            return sum(_arc(x, y) for x, y in zip(p, p[1:]))
        def fastest(i):
            a, b, e, T = k[i][1]['vector'], k[i + 1][1]['vector'], k[i + 1][1].get('easing'), (k[i + 1][0] - k[i][0]) / 0.05
            if T <= 0: return 0
            at = lambda u: _tip([x + (y - x) * acting.ease(e, min(1, max(0, u)), (k[i + 1][1].get('easingArgs') or [None])[0]) for x, y in zip(a, b)], bone == 'torso')
            return max(_arc(at(j / 2 / T), at(j / 2 / T + 1 / T)) for j in range(max(1, int(2 * T))))
        for i in range(len(k) - 1):
            if fastest(i) <= limit: continue
            e = k[i + 1][1].get('easing') or ''
            v = k[i + 1][1]
            v.pop('easingArgs', None)
            v['easing'] = 'easeOutCubic' if 'Expo' in e and e.startswith('easeOut') else 'easeInOutSine' if e in ('', 'linear') else e
            if fastest(i) <= limit: continue
            v['easing'] = 'easeOutQuad' if e.startswith('easeOut') else 'easeInQuad' if e.startswith('easeIn') and 'Out' not in e else 'easeInOutSine'
            need = way(i) * (1.57 if v['easing'] == 'easeInOutSine' else 1.9) / limit * 0.05 - (k[i + 1][0] - k[i][0])
            if need <= 0: continue
            if i > 0:
                room = k[i][0] - k[i - 1][0]
                got = min(need, room * (0.6 if way(i - 1) < 12 else 0.2))
                k[i][0] -= got
                need -= got
            if need > 0.02 and i + 2 < len(k):
                room = k[i + 2][0] - k[i + 1][0]
                k[i + 1][0] += min(need, room * (0.5 if way(i + 1) < 12 else 0.2), 0.2)
        bones[bone]['rotation'] = _put(k)


def perform(data, kind):
    """A compiled file's clips, in place."""
    k = KINDS[kind]
    n = len(k['prefix'])
    for full, clip in data['animations'].items():
        name, bones = full[n:], clip['bones']
        if not k['clips'](name): continue
        held = name in k['held']
        if not held: raised(bones)
        for s in 'rl': reach(bones, s, held)
        if kind != 'papon_boss' or name in SHOTS: follow(bones, name)
        if name in LATE:
            for ch in ('rotation', 'position'):
                for b in ('arm_l', 'arm_l_mesh', 'hand_l') if ch == 'rotation' else ('hand_l',):
                    if ch in bones.get(b, {}): bones[b][ch] = _late(bones[b][ch], clip['animation_length'])
            if 'scale' in bones.get('arm_l_mesh', {}): bones['arm_l_mesh']['scale'] = _late(bones['arm_l_mesh']['scale'], clip['animation_length'])
        acting.act(name, clip, rig(k['hang'], arms=not held))
    # a bone one clip moves, all of them key (GeckoLib leaves an unkeyed one as it was)
    for full, clip in data['animations'].items():
        if kind == 'papon_npc' and not k['clips'](full[n:]): continue
        for b in k['hang']: clip['bones'].setdefault(b, {}).setdefault('rotation', dict(REST))
    if kind == 'papon_boss':
        for clip in data['animations'].values():
            for b in ('leg_r', 'leg_l'): clip['bones'].setdefault(b, {}).setdefault('position', dict(REST))
    return data
