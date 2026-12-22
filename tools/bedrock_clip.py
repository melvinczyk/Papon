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
