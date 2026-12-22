#!/usr/bin/env python3
"""A pack mod's own Bedrock / GeckoLib animation, sampled for a puppet (tools/gen_puppets.py, tools/puppet_view.py clip=...): {bone: (rot degrees, move, scale)} at a time in
seconds, in the puppet's terms (the file's own numbers, y down). Keys linear or catmullrom; easings are read as a smooth step."""
import json
import math
import re
import zipfile

# a puppet's own animations: its jar and the file in it
SOURCES = {'helvar': ('libs/block_factorys_bosses-2.1.2.jar', 'assets/block_factorys_bosses/anim_bosses_rise/entity/knight_boss.animation.json')}


def load(jar, inside):
    with zipfile.ZipFile(jar) as z:
        return json.loads(z.read(inside))['animations']


FUNCS = {'sin': lambda a: math.sin(math.radians(a)), 'cos': lambda a: math.cos(math.radians(a)), 'abs': abs, 'min': min, 'max': max, 'pow': pow, 'sqrt': math.sqrt, 'pi': math.pi}


def number(v, t):
    if isinstance(v, (int, float)):
        return float(v)
    s = str(v).strip().lower()
    try:
        return float(s)
    except ValueError:
        pass
    s = s.replace('query.', '').replace('q.', '').replace('math.', '').replace('anim_time', '(%f)' % t).replace('life_time', '(%f)' % t)
    # only sums of the functions above: a jar's text is never run as anything else
    if not re.fullmatch(r'[0-9a-z.+\-*/(), ]*', s) or any(w not in FUNCS for w in re.findall(r'[a-z]+', s)):
        return 0.0
    try:
        return float(eval(s, {'__builtins__': {}}, FUNCS))
    except Exception:
        return 0.0


def vec(v, t, side='post'):
    while isinstance(v, dict):
        v = v.get('vector', v.get(side, v.get('post', v.get('pre', 0))))
    return [number(x, t) for x in v] if isinstance(v, list) else [number(v, t)] * 3


def channel(c, t):
    if not isinstance(c, dict) or 'vector' in c:
        return vec(c, t)
    keys = sorted(((float(k), v) for k, v in c.items() if re.fullmatch(r'-?[0-9.]+', k)), key=lambda k: k[0])
    if not keys:
        return vec(c, t)
    if t <= keys[0][0]:
        return vec(keys[0][1], t)
    if t >= keys[-1][0]:
        return vec(keys[-1][1], t)
    i = next(n for n in range(1, len(keys)) if keys[n][0] >= t)
    (t0, a), (t1, b) = keys[i - 1], keys[i]
    u = (t - t0) / max(t1 - t0, 1e-6)
    pa, pb = vec(a, t), vec(b, t, 'pre')
    if any(isinstance(k, dict) and k.get('lerp_mode') == 'catmullrom' for k in (a, b)):
        p0, p3 = vec(keys[max(0, i - 2)][1], t), vec(keys[min(len(keys) - 1, i + 1)][1], t, 'pre')
        return [0.5 * (2 * y + (z - x) * u + (2 * x - 5 * y + 4 * z - w) * u * u + (3 * y - x - 3 * z + w) * u ** 3) for x, y, z, w in zip(p0, pa, pb, p3)]
    if isinstance(b, dict) and 'easing' in b and 'inear' not in b['easing']:
        u = u * u * (3 - 2 * u)
    return [x + (y - x) * u for x, y in zip(pa, pb)]


def sample(anim, t):
    out = {}
    for b, c in anim.get('bones', {}).items():
        m = channel(c['position'], t) if 'position' in c else [0, 0, 0]
        out[b] = (channel(c['rotation'], t) if 'rotation' in c else [0, 0, 0], [m[0], -m[1], m[2]], channel(c['scale'], t) if 'scale' in c else [1, 1, 1])
    return out


def eased(kind, args, u):
    """GeckoLib's easings (easings.net), the ones the Chariot uses; any other a smooth step."""
    k = kind[4:] if kind.startswith('ease') else kind
    side, f = next(((s, k[len(s):]) for s in ('InOut', 'In', 'Out') if k.startswith(s)), ('InOut', k))

    def bounce(x):
        n = 7.5625
        for lim, off, add in ((1 / 2.75, 0, 0), (2 / 2.75, 1.5 / 2.75, .75), (2.5 / 2.75, 2.25 / 2.75, .9375)):
            if x < lim:
                return n * (x - off) ** 2 + add
        return n * (x - 2.625 / 2.75) ** 2 + .984375

    c = 1.70158 * (args[0] if args else 1)
    base = {'Back': lambda x: x * x * ((c + 1) * x - c), 'Bounce': lambda x: 1 - bounce(1 - x), 'Sine': lambda x: 1 - math.cos(x * math.pi / 2), 'Quad': lambda x: x * x, 'Cubic': lambda x: x ** 3,
            'Quart': lambda x: x ** 4, 'Expo': lambda x: 0 if x <= 0 else 2 ** (10 * x - 10)}.get(f)
    if kind == 'linear':
        return u
    if base is None:
        return u * u * (3 - 2 * u)
    if side == 'In':
        return base(u)
    if side == 'Out':
        return 1 - base(1 - u)
    return base(2 * u) / 2 if u < .5 else 1 - base(2 - 2 * u) / 2


def keyed(anim, step=0.1):
    """A clip as finale/Body reads it: every channel sampled each {@code step} seconds, radians and model units (y down)."""
    n = float(anim['animation_length'])
    out = {}
    for b, c in anim['bones'].items():
        d = {}
        for ch, name in (('rotation', 'rot'), ('position', 'pos'), ('scale', 'scale')):
            if ch not in c:
                continue
            keys = c[ch]
            still = not isinstance(keys, dict) or 'vector' in keys
            ks = []
            for i in range(1 if still else int(round(n / step)) + 1):
                t = i * step
                v = channel(keys, t)
                if not still:
                    at = sorted(((float(k), x) for k, x in keys.items()), key=lambda k: k[0])
                    j = next((j for j in range(1, len(at)) if at[j][0] >= t - 1e-9), None)
                    if j and isinstance(at[j][1], dict) and 'easing' in at[j][1] and t > at[0][0]:
                        (t0, a), (t1, e) = at[j - 1], at[j]
                        u = eased(e['easing'], e.get('easingArgs'), min(1, (t - t0) / max(t1 - t0, 1e-6)))
                        v = [x + (y - x) * u for x, y in zip(vec(a, t), vec(e, t, 'pre'))]
                if name == 'rot':
                    v = [math.radians(x) for x in v]
                elif name == 'pos':
                    v = [v[0], -v[1], v[2]]
                ks.append([round(t, 3)] + [round(x, 5) for x in v] + [0])
            d[name] = ks
        out[b] = d
    return {'length': n, 'loop': bool(anim.get('loop')), 'bones': out}
