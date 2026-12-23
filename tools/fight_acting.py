#!/usr/bin/env python3
"""The fight's clips made to act: the ending's acting pass (tools/acting.py) for the boss, the vendor, the band and the muchachas, run by their generators
as they write (gen_boss_anims, gen_npc_anims, gen_band_anims, gen_salsa). First their stretched arms, which grew and shrank over whole
seconds between two keys ("rubber arms"): an arm now lengthens only in the move that reaches, and never past what reads as an arm.
Clips with both hands on a thing (HELD) keep their hands: only the body, the hair and the hat act there.
Arms out of the body and feet out of the floor are not done here: client/BodyGuard does both every frame, in the game and the simulator alike."""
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
REST = {'0': {'vector': [0.0, 0.0, 0.0]}}


def _keys(ch): return sorted(((float(t), v) for t, v in ch.items()), key=lambda x: x[0])


def _put(keys): return {'%g' % round(t, 3): v for t, v in keys}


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


def perform(data, kind):
    """A compiled file's clips, in place."""
    k = KINDS[kind]
    n = len(k['prefix'])
    for full, clip in data['animations'].items():
        name, bones = full[n:], clip['bones']
        if not k['clips'](name): continue
        held = name in k['held']
        for s in 'rl': reach(bones, s, held)
        acting.act(name, clip, rig(k['hang'], arms=not held))
    # a bone one clip moves, all of them key (GeckoLib leaves an unkeyed one as it was)
    for full, clip in data['animations'].items():
        if kind == 'papon_npc' and not k['clips'](full[n:]): continue
        for b in k['hang']: clip['bones'].setdefault(b, {}).setdefault('rotation', dict(REST))
    return data
