#!/usr/bin/env python3
"""The finale's puppets (2026-12-21): rigs the scene poses itself, bone by bone (finale/Puppet), where the mob's own model has no
animation for what it is asked to do. One small file each, assets/papon/puppets/<name>.json:

  {"texture": "ns:path", "parts": [{"name", "parent" (index or -1), "pivot" [x y z], "rot" [x y z] radians, "tex" (index into "textures"),
    "quads": [[12 corner numbers, 8 uvs 0..1, 3 normal numbers], ...]}]}

in Minecraft's model space (y down, -z forward, 16 to a block, feet at y 24), corners from the part's pivot, rotations applied Z Y X.

  ignis         Cataclysm's Ignis, read out of its model class (build/finale/ignis/parts.json, tools' bytecode reading of 2026-12-21);
                its picture stays Cataclysm's own, named here and never copied
  helvar, azazel, demon_lord   the bosses the show poses (2026-12-21): their mods' own Bedrock geometry (libs/), their pictures copied
  hydra_head, hydra_neck, naga_head, naga_segment, wisp_<colour>, flamingo   from their model classes' boxes

  horn_sax, horn_trombone  the show's horn section (2026-12-21, the user: "there is a sax and trombone for the song"): the mariachi Papon
                (geo/entity/mariachi, his own picture) without the band's instruments, and a tenor saxophone or a slide trombone built
                here in brass (textures/entity/finale/horns.png); played by finale/Horns

  faces         the four players' skins with their own eyes, brows and mouths painted out (player_<skin>_bare.png): finale/Band moves them

  python3.11 tools/gen_puppets.py [names: every one below that has a function]
"""
import json
import math
import os
import shutil
import sys

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
ASSETS = os.path.join(ROOT, 'src/main/resources/assets/papon')
OUT = os.path.join(ASSETS, 'puppets')


def r4(v):
    return round(float(v), 4)


def box(o, s, uv, tw, th, inf=0.0, mirror=False):
    """ModelPart.Cube: six quads of corners, uvs and normal."""
    x0, y0, z0 = (o[i] - inf for i in range(3))
    x1, y1, z1 = (o[i] + s[i] + inf for i in range(3))
    if mirror:
        x0, x1 = x1, x0
    w, h, d = s
    u, v = uv
    us = [u, u + d, u + d + w, u + d + 2 * w, u + 2 * d + w, u + 2 * d + 2 * w]
    vs = [v, v + d, v + d + h]
    A, B, C, D = (x0, y0, z0), (x1, y0, z0), (x1, y1, z0), (x0, y1, z0)
    E, F, G, H = (x0, y0, z1), (x1, y0, z1), (x1, y1, z1), (x0, y1, z1)
    faces = [((F, B, C, G), (us[2], vs[1], us[4], vs[2]), (1, 0, 0)), ((A, E, H, D), (us[0], vs[1], us[1], vs[2]), (-1, 0, 0)),
             ((F, E, A, B), (us[1], vs[0], us[2], vs[1]), (0, -1, 0)), ((C, D, H, G), (us[2], vs[1], us[3], vs[0]), (0, 1, 0)),
             ((B, A, D, C), (us[1], vs[1], us[2], vs[2]), (0, 0, -1)), ((E, F, G, H), (us[4], vs[1], us[5], vs[2]), (0, 0, 1))]
    out = []
    for c, (a, b, e, f), n in faces:
        if mirror:
            n = (-n[0], n[1], n[2])
        uv4 = ((e, b), (a, b), (a, f), (e, f))
        if abs(a - e) < 1e-6 or abs(b - f) < 1e-6:
            continue
        out.append([r4(x) for p in c for x in p] + [r4(q / m) for t in uv4 for q, m in zip(t, (tw, th))] + list(n))
    return out


def write(name, data):
    os.makedirs(OUT, exist_ok=True)
    p = os.path.join(OUT, name + '.json')
    json.dump(data, open(p, 'w'), separators=(',', ':'))
    print('%s: %d parts, %d quads, %.0f KB' % (name, len(data['parts']), sum(len(q['quads']) for q in data['parts']), os.path.getsize(p) / 1024))


def ignis():
    src = json.load(open(os.path.join(ROOT, 'build/finale/ignis/parts.json')))
    parts = src['parts'] if isinstance(src, dict) and 'parts' in src else list(src.values()) if isinstance(src, dict) else src
    names = [p['name'] for p in parts]
    out = []
    for p in parts:
        q = []
        for b in p['boxes']:
            q += box(b['o'], b['s'], b['uv'], 256, 256, b.get('inf', 0), b.get('mirror', False))
        out.append({'name': p['name'], 'parent': names.index(p['parent']) if p['parent'] in names else -1, 'pivot': [r4(v) for v in p['pivot']],
                    'rot': [r4(v) for v in p['rot']], 'tex': 0, 'quads': q})
    write('ignis', {'textures': ['cataclysm:textures/entity/ignis/ignis_idle_0.png'], 'parts': out})


def picture(jar, inside, name):
    """A picture out of one of the pack's jars (libs/), kept as our own copy: textures/entity/finale/<name>.png; its path."""
    import glob
    import zipfile
    dst = os.path.join(ASSETS, 'textures/entity/finale', name + '.png')
    with zipfile.ZipFile(sorted(glob.glob(os.path.join(ROOT, 'libs', jar + '-*.jar')))[-1]) as z, z.open(inside) as f, open(dst, 'wb') as o:
        shutil.copyfileobj(f, o)
    return 'papon:textures/entity/finale/%s.png' % name


def geo(name, jar, inside, textures, drop=(), glow=()):
    """A mob's own Bedrock geometry as a rig: model space is the file's with y turned down (x and the rotations as they are: GeckoLib
    turns both, the game turns both back). {@code textures}: its picture and, drawn over it full bright, its glowing one."""
    import glob
    import zipfile
    sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
    from finale_animatic import cube_faces
    with zipfile.ZipFile(sorted(glob.glob(os.path.join(ROOT, 'libs', jar + '-*.jar')))[-1]) as z:
        g = json.loads(z.read(inside))['minecraft:geometry'][0]
    tw, th = g['description']['texture_width'], g['description']['texture_height']
    by = {b['name']: b for b in g['bones']}
    order, seen = [], set()

    def put(n):
        if n in seen:
            return
        if by[n].get('parent') in by:
            put(by[n]['parent'])
        seen.add(n)
        order.append(n)

    for n in by:
        put(n)
    out, names = [], []
    for n in order:
        b = by[n]
        par = b.get('parent') if b.get('parent') in by else None
        if n in drop or (par and par not in names):
            continue
        piv = b.get('pivot', [0, 0, 0])
        pp = by[par].get('pivot', [0, 0, 0]) if par else [0, 24, 0]
        q = []
        for c in b.get('cubes', []):
            if 'uv' not in c:
                continue
            for p, uv in cube_faces(c):
                uv = [uv[k] for k in (1, 0, 3, 2)]                    # cube_faces has every picture the other way round (checked against the capture)
                w = [[v[0] - piv[0], -(v[1] - piv[1]), v[2] - piv[2]] for v in p]
                e1, e2 = [w[1][i] - w[0][i] for i in range(3)], [w[3][i] - w[0][i] for i in range(3)]
                nn = [e1[1] * e2[2] - e1[2] * e2[1], e1[2] * e2[0] - e1[0] * e2[2], e1[0] * e2[1] - e1[1] * e2[0]]
                ln = math.sqrt(sum(v * v for v in nn))
                if ln < 1e-9:
                    continue
                q.append([r4(v) for k in w for v in k] + [r4(v) for k in uv for v in (k[0] / tw, k[1] / th)] + [r4(v / ln) for v in nn])
        names.append(n)
        r = b.get('rotation') or (0, 0, 0)
        out.append({'name': n, 'parent': names.index(par) if par else -1, 'pivot': [r4(piv[0] - pp[0]), r4(-(piv[1] - pp[1])), r4(piv[2] - pp[2])],
                    'rot': [r4(math.radians(v)) for v in r], 'tex': 0, 'quads': q})
    if len(textures) > 1:                                             # what shines, over it: the same faces, only where that picture has any
        from PIL import Image
        im = Image.open(os.path.join(ASSETS, textures[1].split(':')[1])).convert('RGBA')
        for p in [dict(p) for p in out]:
            q = []
            for f in p['quads']:
                us, vs = [f[12 + 2 * i] * im.width for i in range(4)], [f[13 + 2 * i] * im.height for i in range(4)]
                x0, x1, y0, y1 = int(max(0, min(us))), int(math.ceil(max(us))), int(max(0, min(vs))), int(math.ceil(max(vs)))
                if x1 > x0 and y1 > y0 and im.crop((x0, y0, x1, y1)).getextrema()[3][1] > 60:
                    q.append([r4(f[i] + 0.03 * f[20 + i % 3]) for i in range(12)] + f[12:])
            if q:
                out.append({'name': p['name'] + '~glow', 'parent': names.index(p['name']), 'pivot': [0, 0, 0], 'rot': [0, 0, 0], 'tex': 1, 'quads': q, 'glow': 1})
    write(name, {'textures': textures, 'parts': out})


def helvar():
    t = 'assets/block_factorys_bosses/textures/entity/knight_boss'
    geo('helvar', 'block_factorys_bosses', 'assets/block_factorys_bosses/geo/entity/knight_boss.geo.json',
        [picture('block_factorys_bosses', t + '.png', 'helvar'), picture('block_factorys_bosses', t + '_emissive.png', 'helvar_glow')], ('root_skeleton2',))
    # his throne, his arm down off his sword; and on his feet at the end of his entrance, the same
    poses('helvar', {'sit': ('animation.intro_animation_pose', 0, {'arm_R': (0, 0, -70)}), 'stand': ('intro_animation', 17, {'arm_R': (68, 0, -8)})}, ('leg_L', 'leg_R'))


def poses(name, specs, legs):
    """What a puppet stands or sits in before it acts (puppets/<name>_poses.json, Puppet.acted): a frame of its mod's own animation, {pose: (clip, seconds, turns about the
    body's upright axes)}, brought to its own feet: the soles on the floor, the hips over the middle. Per bone a quaternion and a move, in the rig's order of bones."""
    import numpy as np
    import bedrock_clip as B
    from puppet_view import zyx
    jar, inside = B.SOURCES[name]
    clips = B.load(os.path.join(ROOT, jar), inside)
    rig = json.load(open(os.path.join(OUT, name + '.json')))['parts']
    out = {}
    for pose, (clip, at, act) in specs.items():
        got = B.sample(clips[clip], at)
        M, L = [], []
        for p in rig:
            r, v, _ = got.get(p['name'], ((0, 0, 0), (0, 0, 0), 1))
            up = M[p['parent']] if p['parent'] >= 0 else np.eye(4)
            m = np.eye(4)
            m[:3, :3], m[:3, 3] = zyx(np.add(p['rot'], np.radians(r))), np.add(p['pivot'], v)
            g = up @ m
            if p['name'] in act:
                g[:3, :3] = zyx(np.radians(act[p['name']])) @ g[:3, :3]
            M.append(g)
            L.append(np.linalg.inv(up) @ g)
        name_at = {p['name']: i for i, p in enumerate(rig) if '~' not in p['name']}
        low = max((M[i][:3, :3] @ np.array(q[3 * k:3 * k + 3]) + M[i][:3, 3])[1] for i, p in enumerate(rig) if p['name'] in legs for q in p['quads'] for k in range(4))
        hip = M[name_at['hips']][:3, 3]
        L[name_at['root']][:3, 3] += np.linalg.inv(M[name_at['all']][:3, :3]) @ np.array([-hip[0], 24 - low, -hip[2]])
        d = {}
        for i, p in enumerate(rig):
            R = L[i][:3, :3]
            w = math.sqrt(max(0, 1 + R[0, 0] + R[1, 1] + R[2, 2])) / 2
            x = math.copysign(math.sqrt(max(0, 1 + R[0, 0] - R[1, 1] - R[2, 2])) / 2, R[2, 1] - R[1, 2])
            y = math.copysign(math.sqrt(max(0, 1 - R[0, 0] + R[1, 1] - R[2, 2])) / 2, R[0, 2] - R[2, 0])
            z = math.copysign(math.sqrt(max(0, 1 - R[0, 0] - R[1, 1] + R[2, 2])) / 2, R[1, 0] - R[0, 1])
            d[p['name']] = [r4(v) for v in (x, y, z, w, *L[i][:3, 3])]
        out[pose] = d
        top = min((M[i][:3, :3] @ np.array(q[3 * k:3 * k + 3]) + M[i][:3, 3])[1] for i, p in enumerate(rig) if p['name'] in ('head', 'helmet') for q in p['quads'] for k in range(4))
        print('%s %s: %.2f blocks tall, seat %.2f' % (name, pose, (low - top) / 16, (low - hip[1]) / 16))
    json.dump(out, open(os.path.join(OUT, name + '_poses.json'), 'w'), separators=(',', ':'))


def azazel():
    t = 'assets/netherman/textures/entity/azazel_human'
    geo('azazel', 'netherman', 'assets/netherman/geo/azazel_human.geo.json', [picture('netherman', t + '.png', 'azazel'), picture('netherman', t + '_emissive.png', 'azazel_glow')])


def demon_lord():
    t = 'assets/realmrpg_demons/textures/entities/ancient_demon_lord'
    geo('demon_lord', 'realmrpg_demons', 'assets/realmrpg_demons/geo/demon_lord.geo.json',
        [picture('realmrpg_demons', t + '.png', 'demon_lord'), picture('realmrpg_demons', t + '_glow.png', 'demon_lord_glow')])


def boxes(name, textures, tw, th, parts):
    """A rig from plain boxes: (name, parent, pivot, [(uv, corner, size, grown, mirrored)], texture, glow)."""
    out, names = [], []
    for n, par, piv, bs, tex, glow in parts:
        q = []
        for b in bs:
            q += box(b[1], b[2], b[0], tw, th, b[3] if len(b) > 3 else 0, len(b) > 4 and b[4])
        names.append(n)
        out.append({'name': n, 'parent': names.index(par) if par else -1, 'pivot': list(piv), 'rot': [0, 0, 0], 'tex': tex, 'quads': q, **({'glow': 1} if glow else {})})
    write(name, {'textures': textures, 'parts': out})


def hydra():
    """The Twilight Forest's Hydra, the parts that are entities of their own (HydraHeadModel, HydraNeckModel): a head and its jaw, a length of neck."""
    t = [picture('twilightforest', 'assets/twilightforest/textures/model/hydra4.png', 'hydra')]
    boxes('hydra_head', t, 512, 256, [
        ('head', None, (0, 0, 0), [((272, 0), (-16, -14, -32), (32, 24, 32)), ((272, 56), (-15, -2, -56), (30, 12, 24)), ((272, 132), (-15, 10, -20), (30, 8, 16)),
                                   ((128, 200), (-2, -30, -12), (4, 24, 24)), ((272, 156), (-12, 10, -49), (2, 5, 2)), ((272, 156), (10, 10, -49), (2, 5, 2)),
                                   ((280, 156), (-8, 9, -49), (16, 2, 2)), ((280, 160), (-10, 9, -45), (2, 2, 16)), ((280, 160), (8, 9, -45), (2, 2, 16))], 0, 0),
        ('jaw', 'head', (0, 10, -20), [((272, 92), (-15, 0, -32), (30, 8, 32)), ((272, 156), (-10, -5, -29), (2, 5, 2)), ((272, 156), (8, -5, -29), (2, 5, 2)),
                                       ((280, 156), (-8, -1, -29), (16, 2, 2)), ((280, 160), (-10, -1, -25), (2, 2, 16)), ((280, 160), (8, -1, -25), (2, 2, 16))], 0, 0),
        ('frill', 'head', (0, 0, -14), [((272, 200), (-24, -40, 0), (48, 48, 4))], 0, 0)])
    boxes('hydra_neck', t, 512, 256, [('neck', None, (0, 0, 0), [((128, 136), (-16, -16, -16), (32, 32, 32)), ((128, 200), (-2, -23, 0), (4, 24, 24))], 0, 0)])


def naga():
    for n, f in (('naga_head', 'nagahead_dazed'), ('naga_segment', 'nagasegment')):
        boxes(n, [picture('twilightforest', 'assets/twilightforest/textures/model/%s.png' % f, n)], 64, 32, [('body', None, (0, 0, 0), [((0, 0), (-8, -12, -8), (16, 16, 16))], 0, 0)])


WISPS = {'blue': '', 'green': '_green', 'red': '_red', 'purple': '_purple'}


def wisps():
    """Groid World's Wisp in the four players' colours (wisp/client/WispRenderer): body, mouth and tail; a body per face (open eyes, happy ^ ^,
    half shut), its eyes lit over it; the scene shows one at a time."""
    base = os.path.join(ROOT, '../GroidCinematics/GroidWorld/src/main/resources/assets/groidcinematics/textures/entity/wisp')
    for c, suffix in WISPS.items():
        t = []
        for f in ('', '_happy', '_sad'):
            for kind, src in (('', suffix + f), ('_glow', '_glow' + f)):
                shutil.copyfile(base + src + '.png', os.path.join(ASSETS, 'textures/entity/finale/wisp_%s%s%s.png' % (c, f, kind)))
                t.append('papon:textures/entity/finale/wisp_%s%s%s.png' % (c, f, kind))
        body = [((0, 0), (-4, -4.5, -4), (8, 9, 8))]
        parts = [('body', None, (0, 0, 0), [], 0, 0)]
        for i, f in enumerate(('open', 'happy', 'shut')):
            parts += [(f, 'body', (0, 0, 0), body, 2 * i, 0), (f + '_eyes', f, (0, 0, 0), [(body[0][0], body[0][1], body[0][2], 0.03)], 2 * i + 1, 1)]
        parts += [('mouth', 'body', (0, 0, 0), [((0, 28), (-1, 1.5, -4.06), (2, 3, 1))], 0, 1), ('tail', 'body', (0, 4.5, 0), [((0, 17), (-4, 0, -4), (8, 3, 8))], 0, 0)]
        boxes('wisp_' + c, t, 32, 32, parts)


def flamingo():
    """The Helium Flamingo (Artifacts, worn round the waist: BeltModel.createHeliumFlamingo)."""
    boxes('flamingo', [picture('artifacts', 'assets/artifacts/textures/entity/wearable/helium_flamingo.png', 'flamingo')], 64, 64, [
        ('body', None, (0, 0, 0), [((16, 36), (-1, 1, -14), (2, 3, 5)), ((0, 18), (4, 9, -7), (4, 4, 14)), ((0, 0), (-8, 9, -7), (4, 4, 14)), ((36, 0), (-4, 9, 3), (8, 4, 4)),
                                   ((36, 8), (-4, 9, -7), (8, 4, 4)), ((0, 36), (-2, 1, -9), (4, 11, 4))], 0, 0)])


# ------------------------------------------------------------------ the horn section

WORN = ('root', 'torso', 'body', 'brow_r', 'brow_l', 'arm_r', 'arm_r_mesh', 'hand_r', 'arm_l', 'arm_l_mesh', 'hand_l', 'leg_r', 'leg_l', 'mouth', 'lip_up',
        'mouth_in', 'teeth', 'lip_low', 'tongue', 'pant_r', 'pant_l', 'shirt', 'eyelids', 'jacket', 'sleeve_r', 'sleeve_l', 'sombrero', 'cheek_r', 'cheek_l')
# the swatches of horns.png, 16 px each: colour, highlight, shadow
SWATCH = {'brass': ((222, 170, 58), (255, 236, 150), (168, 112, 28)), 'dark': ((176, 122, 34), (222, 170, 70), (120, 78, 18)), 'bell': ((120, 74, 16), (160, 104, 30), (70, 40, 8)),
          'silver': ((196, 200, 210), (246, 248, 255), (128, 134, 148)), 'black': ((30, 28, 32), (74, 72, 82), (14, 12, 16)), 'cork': ((186, 140, 92), (212, 172, 124), (140, 100, 62)),
          'pearl': ((238, 234, 224), (255, 255, 255), (190, 184, 172)), 'red': ((150, 32, 30), (196, 60, 52), (96, 16, 18))}


def swatches():
    from PIL import Image
    n = list(SWATCH)
    im = Image.new('RGBA', (16 * len(n), 16))
    for k, name in enumerate(n):
        base, hi, lo = SWATCH[name]
        for y in range(16):
            for x in range(16):
                # polished: a bright band down one side, a dark edge on the other, a glint across
                c = hi if x in (3, 4) else base if x < 11 else tuple((a + b) // 2 for a, b in zip(base, lo)) if x < 14 else lo
                if y in (0,) and c != hi:
                    c = tuple((a + b) // 2 for a, b in zip(c, hi))
                if y == 15:
                    c = lo
                im.putpixel((16 * k + x, y), tuple(c) + (255,))
    im.save(os.path.join(ASSETS, 'textures/entity/finale/horns.png'))
    return {name: k for k, name in enumerate(n)}


def metal(o, s, name, cells):
    """A box of one metal, the whole swatch on every face. Geo space round the pivot."""
    k, n = cells[name], len(cells)
    q = box([o[0], -(o[1] + s[1]), o[2]], s, (0, 0), 1, 1)     # (x as it is: the game mirrors the file's, his left is +x)
    out = []
    for f in q:
        w = [k / n + .001, (k + 1) / n - .001]
        uv = [w[1], 0.01, w[0], 0.01, w[0], 0.99, w[1], 0.99]
        pts, nn = [f[i:i + 3] for i in range(0, 12, 3)], f[20:23]
        out.append([r4(v) for p in pts for v in p] + [r4(v) for v in uv] + [r4(v) for v in nn])
    return out


def sax(C):
    """A tenor, the mouthpiece at (0, 0, 0) (his lips), forward -Z: the neck, the body down his front, the bow, the bell up and out."""
    b = lambda o, s, n: metal(o, s, n, C)
    q = b([-.6, -.7, -2.2], [1.2, 1.2, 2.4], 'black') + b([-.45, -.55, -3.2], [.9, .9, 1.1], 'cork')                         # mouthpiece, cork
    q += b([-.5, -.5, -5.2], [1, 1, 2.1], 'brass') + b([-.6, -1.6, -5.9], [1.2, 1.9, 1.2], 'brass')                         # the neck and its bend
    q += b([-.8, -5, -6.1], [1.6, 3.6, 1.6], 'brass') + b([-.95, -5.4, -6.25], [1.9, .6, 1.9], 'silver')                      # the body, its collar
    q += b([-1, -11.2, -6.3], [2, 6, 2], 'brass') + b([-1.15, -11.6, -6.45], [2.3, .5, 2.3], 'silver')
    q += b([-1.1, -14, -7.6], [2.2, 2.6, 3.4], 'brass') + b([-1.2, -14.3, -9.8], [2.4, 2.5, 2.6], 'brass')                  # the bow
    q += b([-1.3, -12.2, -10.6], [2.6, 3.2, 2.6], 'brass') + b([-1.7, -9.2, -11.4], [3.4, 2.6, 3.4], 'brass')             # the bell flaring
    q += b([-2.4, -6.8, -12.4], [4.8, 1.6, 4.8], 'brass') + b([-3.1, -5.4, -13.2], [6.2, .8, 6.2], 'brass') + b([-2.5, -4.65, -12.6], [5, .1, 5], 'bell')
    for i, y in enumerate((-4.6, -6.3, -7.9, -9.5)):                                                                      # pads, pearls, a rod
        q += b([1, y, -6.1], [.6, 1.2, 1.4], 'dark') + b([-1.7, y + .1, -6.0], [.7, .9, 1.1], 'dark') + b([-.4, y + .2, -6.75], [.8, .8, .5], 'pearl')
    q += b([1.25, -11, -5.2], [.35, 8.6, .35], 'silver') + b([-1.6, -13.4, -8.2], [.5, 1.6, 1.6], 'dark')
    return {'horn': q}


def trombone(C):
    """The mouthpiece at (0, 0, 0), forward -Z: the inner slide's two tubes one over the other, the outer slide its own part (it runs), the
    bell's tube back past his left cheek and out in front again."""
    b = lambda o, s, n: metal(o, s, n, C)
    q = b([-.6, -.6, -1.0], [1.2, 1.2, 1.0], 'silver') + b([-.4, -.4, -2.6], [.8, .8, 1.8], 'silver')
    q += b([-.35, -.35, -13], [.7, .7, 10.6], 'silver') + b([-.35, -3.35, -13], [.7, .7, 10.6], 'silver')                  # the inner slide
    q += b([-.45, -3.2, -3.4], [.9, 3.2, .7], 'brass')                                                                       # the brace his left hand holds
    q += b([-.35, -3.4, -2.6], [5.2, .8, .8], 'brass') + b([4.0, -3.4, -2.6], [.9, 6.2, .9], 'brass')                        # across to the bell's side
    q += b([4.0, 2.4, -9.4], [.9, .9, 7.6], 'brass') + b([3.7, 2.1, -6.2], [1.5, 1.5, .6], 'silver')                       # the bell's tube forward
    q += b([3.75, 2.15, -12.0], [1.4, 1.4, 2.8], 'brass') + b([3.2, 1.6, -13.8], [2.5, 2.5, 1.9], 'brass')
    q += b([2.35, .75, -15.2], [4.2, 4.2, 1.5], 'brass') + b([1.35, -.25, -16.0], [6.2, 6.2, .9], 'brass') + b([1.95, .35, -16.06], [5, 5, .1], 'bell')
    s = b([-.55, -.55, -15.4], [1.1, 1.1, 9.6], 'brass') + b([-.55, -3.55, -15.4], [1.1, 1.1, 9.6], 'brass')
    s += b([-.6, -3.6, -16.4], [1.2, 4.2, 1.2], 'brass') + b([-.7, -2.4, -17.0], [1.4, 1.8, .7], 'silver')                 # the crook, its bumper
    s += b([-.4, -2.8, -6.8], [.8, 2.6, .8], 'silver')                                                                       # the brace his right hand runs
    return {'horn': q, 'slide': s}


def horns():
    sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
    from finale_animatic import cube_faces
    g = json.load(open(os.path.join(ASSETS, 'geo/entity/mariachi.geo.json')))['minecraft:geometry'][0]
    tw, th = g['description']['texture_width'], g['description']['texture_height']
    C = swatches()
    by = {b['name']: b for b in g['bones']}
    for name, build in (('horn_sax', sax), ('horn_trombone', trombone)):
        parts, names = [], []

        def add(n, parent, piv, rot, tex, quads):
            parts.append({'name': n, 'parent': names.index(parent) if parent else -1, 'pivot': [r4(v) for v in piv], 'rot': [r4(math.radians(rot[0])), r4(-math.radians(rot[1])), r4(-math.radians(rot[2]))],
                          'tex': tex, 'quads': quads})
            names.append(n)

        for n in WORN:
            b = by[n]
            par, piv = b.get('parent'), b.get('pivot', [0, 0, 0])
            pp = by[par].get('pivot', [0, 0, 0]) if par else [0, 24, 0]
            q = []
            for c in b.get('cubes', []):
                for p, uv in cube_faces(c):
                    w = [[v[0] - piv[0], -(v[1] - piv[1]), v[2] - piv[2]] for v in p]
                    e1, e2 = [w[1][i] - w[0][i] for i in range(3)], [w[3][i] - w[0][i] for i in range(3)]
                    nn = [e1[1] * e2[2] - e1[2] * e2[1], e1[2] * e2[0] - e1[0] * e2[2], e1[0] * e2[1] - e1[1] * e2[0]]
                    ln = math.sqrt(sum(v * v for v in nn)) or 1
                    nn = [v / ln for v in nn]
                    mid = [sum(v[i] for v in p) / 4 - (c['origin'][i] + c['size'][i] / 2) for i in range(3)]
                    if not c.get('rotation') and mid[0] * nn[0] - mid[1] * nn[1] + mid[2] * nn[2] < 0:
                        nn = [-v for v in nn]
                    q.append([r4(v) for k in w for v in k] + [r4(v) for k in uv for v in (k[0] / tw, k[1] / th)] + [r4(v) for v in nn])
            add(n, par, [piv[0] - pp[0], -(piv[1] - pp[1]), piv[2] - pp[2]], b.get('rotation') or (0, 0, 0), 0, q)
        lips = [0, 10.5, -8.4]
        bp = by['body']['pivot']
        made = build(C)
        add('horn', 'body', [lips[0] - bp[0], -(lips[1] - bp[1]), lips[2] - bp[2]], (0, 0, 0), 1, made['horn'])
        if 'slide' in made:
            add('slide', 'horn', [0, 0, 0], (0, 0, 0), 1, made['slide'])
        write(name, {'textures': ['papon:textures/entity/mariachi.png', 'papon:textures/entity/finale/horns.png'], 'parts': parts})


# what moves on each player's face, as (column, row) of the skin's front: the colour of the skin under it. (2026-12-21, the user: "look at
# their skins each deeply") blindhustler: brows, one eye open (the other is shut on the skin and stays shut), a small mouth over the collar;
# Zerobarbecue117: tall eyes, an open mouth with its tongue out; mysteriousmex21: brows, eyes behind red glasses, a moustache and a beard round
# the mouth; melvin0czyk: the glowing eyes only.
BARE = {
    'melvin0czyk': {(c, 3): '000000' for c in (1, 2, 5, 6)},
    'blindhustler': {**{(c, 3): '907267' for c in (1, 2, 5, 6)}, (5, 4): '907267', (6, 4): '907267', (3, 6): 'C7AC91', (4, 6): 'C7AC91'},
    'zerobarbecue117': {**{(c, r): h for c in (1, 6) for r, h in ((2, '02AACC'), (3, '06ACCD'), (4, '08ACCD'))}, (3, 5): '22B5D2', (4, 5): '63D222',
                        (3, 6): '0DAECE', (4, 6): '0DAECE', (3, 7): '0AADCE', (4, 7): '0AADCE'},
    'mysteriousmex21': {(c, r): '412415' for c, r in ((1, 3), (2, 3), (5, 3), (6, 3), (1, 4), (2, 4), (5, 4), (6, 4), (3, 5), (4, 5), (2, 6), (5, 6))},
}


def faces():
    """textures/entity/finale/player_<skin>_bare.png: the skin with those painted out; finale/Band puts the skin's own pixels back, moving."""
    for n, px in BARE.items():
        from PIL import Image
        f = os.path.join(ASSETS, 'textures/entity/finale/player_%s' % n)
        im = Image.open(f + '.png').convert('RGBA')
        for (c, r), h in px.items():
            im.putpixel((8 + c, 8 + r), tuple(int(h[k:k + 2], 16) for k in (0, 2, 4)) + (255,))
        im.save(f + '_bare.png')


if __name__ == '__main__':
    for n in (sys.argv[1].split(',') if len(sys.argv) > 1 else ('ignis', 'helvar', 'azazel', 'demon_lord', 'hydra', 'naga', 'wisps', 'flamingo', 'horns', 'faces')):
        globals()[n]()
