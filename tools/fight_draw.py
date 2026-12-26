#!/usr/bin/env python3.11
"""Draws the fight's cutscenes from what the simulator wrote (tools/fight_draw.sh runs both; src/test: fight/FightDraw). No game.

The camera, its grade, the poses, his face and the stands' poses are the game's own code; the sets are the game's blocks. Drawn here: blocks from
their models with a light flood and corner shade, the actors, the crowd, the serpents, the van, the moon, the picture's bars and subtitles.
Filled in by the GPU where there is one (tools/fight_gpu.py; --cpu or FIGHT_DRAW=cpu: here, a processor a picture, five times as long).
NOT drawn: particles, El Gigante, spell effects (the names of what a take shows are under each picture's title); sounds. Those still want the game."""
import re
import glob
import json
import math
import multiprocessing as mp
import os
import sys
import time

# one thread a picture: the pictures are what runs side by side
os.environ['NUMBA_NUM_THREADS'] = os.environ['OMP_NUM_THREADS'] = os.environ['VECLIB_MAXIMUM_THREADS'] = '1'

import cv2  # noqa: E402
import numpy as np  # noqa: E402
from numba import njit  # noqa: E402
from PIL import Image, ImageDraw, ImageFont

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import finale_animatic as F  # noqa: E402
import finale_raster as R  # noqa: E402
import fight_gpu  # noqa: E402

cv2.setNumThreads(0)
ROOT = F.ROOT
OUT = os.path.join(ROOT, 'build/fight')
DRAW = os.path.join(OUT, 'draw')
CELL = (480, 270)
AA = 2
BAR = 0.105                                   # each black bar, of the picture's height (client/Cinematic)
LANG = json.load(open(os.path.join(F.ASSETS, 'lang/en_us.json')))
SKY_TOP, SKY_LOW = np.array([0.47, 0.65, 1.0]), np.array([0.72, 0.83, 1.0])
DEAD_FOG = np.array([0.05, 0.06, 0.10])


# ---------------------------------------------------------------- blocks, from their models


def asset(ref, kind, ext):
    ns, path = ref.split(':') if ':' in ref else ('minecraft', ref)
    if ns == 'papon':
        f = os.path.join(F.ASSETS, kind, path + ext)
        return open(f, 'rb').read() if os.path.exists(f) else None
    return F.Real.read(ns, '%s/%s%s' % (kind, path, ext))


def model(ref):
    raw = asset(ref, 'models', '.json')
    if raw is None:
        return {'textures': {}, 'elements': []}
    m = json.loads(raw)
    up = model(m['parent']) if 'parent' in m and not m['parent'].startswith('builtin') else {'textures': {}, 'elements': []}
    return {'textures': {**up['textures'], **m.get('textures', {})}, 'elements': m.get('elements') or up['elements']}


def picture(ref):
    from io import BytesIO
    raw = asset(ref, 'textures', '.png')
    if raw is None:
        return None
    im = np.asarray(Image.open(BytesIO(raw)).convert('RGBA'), np.float32) / 255
    return im[:im.shape[1]]


def models_of(state):
    """(model name, x, y) of a block state."""
    name, _, st = state.partition('{')
    props = dict(kv.split('=') for kv in st.rstrip('}').split(', ')) if st else {}
    raw = asset(name, 'blockstates', '.json')
    if raw is None:
        return []
    j = json.loads(raw)
    one = lambda v: v[0] if isinstance(v, list) else v
    out = []
    if 'variants' in j:
        for k, v in j['variants'].items():
            if all(props.get(a.split('=')[0]) == a.split('=')[1] for a in k.split(',') if a):
                out.append(one(v))
                break
    for part in j.get('multipart', []):
        w = part.get('when')
        test = lambda c: all(props.get(k, 'false') in str(v).split('|') for k, v in c.items())
        if not w or (any(test(c) for c in w['OR']) if 'OR' in w else test(w)):
            out.append(one(part['apply']))
    return [(v['model'], v.get('x', 0), v.get('y', 0)) for v in out]


def rotation(x, y):
    return F.Ry(-y)[:3, :3] @ F.Rx(-x)[:3, :3]


GLOW = {'lantern': 15, 'campfire': 15, 'glowstone': 15, 'sea_lantern': 15, 'shroomlight': 15, 'ochre_froglight': 15, 'smoker': 13, 'arena_brazier': 15, 'spirit_brazier': 15,
        'muertos_candles': 14, 'ectoplasm': 12, 'muertos_skull': 7, 'potato_eye': 15, 'redstone_lamp': 15, 'end_rod': 14, 'torch': 14, 'wall_torch': 14, 'soul_lantern': 10, 'soul_campfire': 10}
BEATS = json.load(open(os.path.join(F.ASSETS, 'voice/boss2.json')))['beats']
TINT = {'grass_block': F.GRASS_TINT, 'oak_leaves': np.array([0.35, 0.6, 0.2]), 'short_grass': F.GRASS_TINT, 'grass': F.GRASS_TINT}


def baked(state):
    """The faces of a state: [(corners 4x3 in the block, uv 4x2 (0..1), texture ref, normal, on the block's edge, tinted)], whole cube?"""
    faces, whole = [], False
    for ref, rx, ry in models_of(state):
        m = model(ref)
        M = rotation(rx, ry)
        for e in m['elements']:
            lo, hi = np.array(e['from'], float), np.array(e['to'], float)
            Q, _ = F.box_quads(lo, hi)
            if (lo == 0).all() and (hi == 16).all() and len(e['faces']) == 6:
                whole = True
            for (face, (_, n)), q in zip(F.FACES.items(), Q):
                fc = e['faces'].get(face)
                if not fc:
                    continue
                tex = fc['texture']
                for _k in range(8):
                    if not tex.startswith('#'):
                        break
                    tex = m['textures'].get(tex[1:], 'minecraft:block/stone')
                x, y, z = q[:, 0], q[:, 1], q[:, 2]
                uv = np.stack({'up': (x, z), 'down': (x, 16 - z), 'north': (16 - x, 16 - y), 'south': (x, 16 - y), 'west': (z, 16 - y), 'east': (16 - z, 16 - y)}[face], 1)
                if 'uv' in fc:
                    a, b, u = uv.min(0), uv.max(0), np.array(fc['uv'], float)
                    uv = u[:2] + (uv - a) / np.where(b > a, b - a, 1) * (u[2:] - u[:2])
                edge = abs((q @ np.abs(n))[0] - (16 if sum(n) > 0 else 0)) < 1e-6
                if 'rotation' in e:
                    r = e['rotation']
                    q = (q - r['origin']) @ {'x': F.Rx, 'y': F.Ry, 'z': F.Rz}[r['axis']](r['angle'])[:3, :3].T + r['origin']
                    edge = False
                faces.append(((q / 16 - 0.5) @ M.T + 0.5, uv / 16, tex, np.rint(M @ np.array(n, float)).astype(int), edge, 'tintindex' in fc))
    return faces, whole


@njit(cache=True)
def flood(solid, start):
    """Light spread from cell to cell, a level lost at each, none through what is solid (sources may be solid)."""
    X, Y, Z = solid.shape
    lv = start.copy()
    q = np.empty((X * Y * Z * 2, 3), np.int32)
    n = 0
    for x in range(X):
        for y in range(Y):
            for z in range(Z):
                if lv[x, y, z] > 1:
                    q[n, 0], q[n, 1], q[n, 2] = x, y, z
                    n += 1
    i = 0
    while i < n:
        x, y, z = q[i]
        i += 1
        v = lv[x, y, z] - 1
        for a, b, c in ((1, 0, 0), (-1, 0, 0), (0, 1, 0), (0, -1, 0), (0, 0, 1), (0, 0, -1)):
            p, r, s = x + a, y + b, z + c
            if 0 <= p < X and 0 <= r < Y and 0 <= s < Z and not solid[p, r, s] and lv[p, r, s] < v and n < q.shape[0]:
                lv[p, r, s] = v
                if v > 1:
                    q[n, 0], q[n, 1], q[n, 2] = p, r, s
                    n += 1
    return lv


def page(text, share, most=84):
    """The page of a long line that is up by now (client/fight/Subtitles.java)."""
    out = []

    def add(s):
        if out and len(out[-1]) + 1 + len(s) <= most:
            out[-1] += ' ' + s
        else:
            out.append(s)

    if len(text) <= most:
        return text
    for s in re.split(r'(?<=[.!?]) ', text):
        while len(s) > most and s.rfind(', ', 0, most + 2) >= 0:
            cut = s.rfind(', ', 0, most + 2)
            add(s[:cut + 1])
            s = s[cut + 2:]
        add(s)
    at, whole = 0, sum(map(len, out))
    for s in out:
        at += len(s)
        if at > share * whole:
            return s
    return out[-1]


class Set:
    """A set's faces with the block and sky light at each corner, in chunks for the camera to look through."""

    def __init__(self, name, atlas, ruin=None):
        soul, name = name == 'soul', 'truck' if name == 'soul' else name
        j = json.load(open(os.path.join(OUT, 'set_%s.json' % name)))
        if soul:                                                            # (PaponBossEntity.shopScene: the fire he cooks on)
            j['palette'] = [p.replace('minecraft:campfire', 'minecraft:soul_campfire') for p in j['palette']]
        off = np.array(j.get('at', [0, 0, 0]), float)
        b = np.array(j['blocks'], np.int64).reshape(-1, 4)
        palette = list(j['palette'])
        if name in ('truck', 'field'):
            grass, dirt = len(palette), len(palette) + 1
            palette += ['minecraft:grass_block{snowy=false}', 'minecraft:dirt']
            if name == 'field':
                b = b[:0]
            g = np.arange(-46, 56)
            gx, gz = [v.ravel() for v in np.meshgrid(g, g)]
            b = np.concatenate([b, np.stack([gx, np.full_like(gx, -1), gz, np.full_like(gx, grass)], 1)])
        kinds = [baked(s) for s in palette]
        names = [s.split('{')[0].split(':')[1] for s in palette]
        texs = {}
        clear = []
        for fs, _ in kinds:
            c = False
            for f in fs:
                if f[2] not in texs:
                    im = picture(f[2])
                    texs[f[2]] = im if im is not None else np.ones((16, 16, 4), np.float32) * [1, 0, 1, 1]
                c |= texs[f[2]][..., 3].min() < 0.9
            clear.append(c)
        lo = b[:, :3].min(0) - 2
        dim = b[:, :3].max(0) - lo + 4
        self.lo, self.off = lo, off
        solid, glow = np.zeros(dim, bool), np.zeros(dim, np.int32)
        for i, (fs, whole) in enumerate(kinds):
            at = tuple((b[b[:, 3] == i][:, :3] - lo).T)
            if whole and not clear[i]:
                solid[at] = True
            lit = GLOW.get(names[i], 0)
            if lit and 'lit=false' not in palette[i]:
                glow[at] = lit
        sky = np.where(np.cumsum(solid[:, ::-1], 1)[:, ::-1] == 0, 15, 0).astype(np.int32)
        self.solid, self.sky, self.block = solid, flood(solid, sky), flood(solid, glow)
        # what is torn out of it, and when (boss/Ruin): each block's going and coming back; the faces that are only to be seen then
        gone, back = np.full(dim, 1e9, np.float32), np.full(dim, 1e9, np.float32)
        if ruin:
            r = np.array(ruin['blocks'], np.int64).reshape(-1, 5)
            at = tuple((r[:, :3] - lo).T)
            gone[at], back[at] = r[:, 3], r[:, 4]
            open_ = solid & (gone > 1e8)
            sky2 = np.where(np.cumsum(open_[:, ::-1], 1)[:, ::-1] == 0, 15, 0).astype(np.int32)
            self.sky2, self.block2 = flood(open_, sky2), flood(open_, glow)
        P, UV, T, L, S, C, W = [], [], [], [], [], [], []
        for i, (fs, whole) in enumerate(kinds):
            cells = b[b[:, 3] == i][:, :3]
            for q, uv, tex, n, edge, tinted in fs:
                use = cells
                hid = np.zeros(len(cells), bool)
                if edge:
                    over = tuple((cells + n - lo).T)
                    hid = solid[over]
                    keep = ~hid | (gone[over] < 1e8)
                    use, hid = cells[keep], hid[keep]
                if not len(use):
                    continue
                im = texs[tex]
                tid = atlas.add('set/' + tex, im)
                front = use - lo + (n if edge else 0)
                lt = np.repeat(np.stack([self.sky[tuple(front.T)], self.block[tuple(front.T)]], 1)[:, None].astype(float), 4, 1)
                shade = np.full((len(use), 4), F.face_shade(n.astype(float)) if names[i] not in ('ectoplasm', 'muertos_candles') else 1.0)
                if whole and edge:
                    axes = [k for k in range(3) if n[k] == 0]
                    for k in range(4):
                        a, c = np.zeros(3, int), np.zeros(3, int)
                        a[axes[0]], c[axes[1]] = 1 if q[k][axes[0]] > 0.5 else -1, 1 if q[k][axes[1]] > 0.5 else -1
                        cs = [front, front + a, front + c, front + a + c]
                        so = [solid[tuple(v.T)] for v in cs]
                        so[3] = so[3] | (so[1] & so[2])
                        sm = np.zeros((len(use), 2))
                        for v, s in zip(cs, so):
                            here = np.stack([self.sky[tuple(v.T)], self.block[tuple(v.T)]], 1).astype(float)
                            sm += np.where(s[:, None], lt[:, k] if v is not front else here, here)
                        shade[:, k] *= (1 + sum(np.where(s, 0.2, 1.0) for s in so[1:])) / 4
                        lt[:, k] = sm / 4
                if GLOW.get(names[i], 0) >= 14 and not whole:
                    lt[:, :, 1] = 15
                col = np.ones(3) if not tinted else TINT.get(names[i], F.GRASS_TINT)
                P.append(q[None] + use[:, None] + off)
                UV.append(np.broadcast_to(uv * im.shape[1], (len(use), 4, 2)))
                T.append(np.full(len(use), tid, np.int64))
                L.append(lt)
                S.append(shade[..., None] * col)
                C.append(use)
                own, by = tuple((use - lo).T), tuple(front.T)
                if hid.any():
                    lt[hid] = np.stack([self.sky2[by], self.block2[by]], 1)[hid][:, None]
                    shade[hid] = 0.80 * (F.face_shade(n.astype(float)))
                    S[-1] = shade[..., None] * col
                # (there from the first to the second of these and after the third; and what hides it gone from the fourth to the fifth, if anything does)
                W.append(np.stack([gone[own], back[own], np.where(hid, gone[by], -1), np.where(hid, back[by], 2e9)], 1))
        P, UV, T, L, S, C, W = (np.concatenate(v) for v in (P, UV, T, L, S, C, W))
        key = (C // 12) @ [1, 1000, 1000000]
        o = np.argsort(key, kind='stable')
        self.P, self.UV, self.T, self.L, self.S, self.W = (np.ascontiguousarray(v[o]) for v in (P, UV, T, L, S, W))
        self.moves = ((self.W[:, 0] < 1e8) | (self.W[:, 2] >= 0))
        key = key[o]
        cut = np.flatnonzero(np.diff(key)) + 1
        self.chunks = [(a, z, R.box_of(self.P[a:z])) for a, z in zip(np.r_[0, cut], np.r_[cut, len(key)])]
        self.flags = j['flags']
        self.name = name

    def level(self, at):
        c = np.floor(np.asarray(at, float) - self.off).astype(int) - self.lo
        if (c < 0).any() or (c >= self.solid.shape).any():
            return 15.0, 0.0
        if self.solid[tuple(c)]:
            c[1] = min(c[1] + 1, self.solid.shape[1] - 1)
        return float(self.sky[tuple(c)]), float(self.block[tuple(c)])


# ---------------------------------------------------------------- light


_dusk = {}


def dusk():
    """The sky the fight is under (boss/Dusk, written down by FightDraw)."""
    if not _dusk:
        d = json.load(open(os.path.join(OUT, 'dusk.json')))
        q = np.array(d['sky'], float).reshape(-1, 4, 7)
        n = np.array(d['stars'], float).reshape(-1, 4, 7)
        _dusk.update(light=d['light'], moonlight=d['moonlight'], deep=np.array(d['deep']), layers=[[np.ascontiguousarray(x) for x in (w[..., :3], w[..., 3:6], w[..., 6])] for w in (q, n)])
    return _dusk


class Light:
    """The lightmap (vanilla's by day, darkened as client/NightLight does)."""

    def __init__(self, fr):
        self.n = fr.get('night', 0) * (1 - fr['lit'])
        d, m = dusk(), fr.get('dark', 0)                                                # (client/NightLight: the sky's share of the light)
        self.sun = 1 + (np.array(d['light']) * (1 - m) + np.array(d['moonlight']) * m - 1) * fr.get('dusk', 0)
        k, l = fr['key'], fr.get('moonlit', 0)
        self.dead, self.crimson = l == 2 and not fr.get('bone'), k.startswith('P3_') and fr['form'] >= 3 or 'fires' in fr and fr['form'] == 3 and (l < 2 or fr['bone'])
        self.fires, self.cold = fr.get('fires', 1), fr.get('cold', 0)

    def rgb(self, sky, block):
        sky, block = np.asarray(sky, float), np.asarray(block, float)
        s = F.curve(sky)
        b = F.curve(block)
        c = np.stack([s * self.sun[0] + b, s * self.sun[1] + b * 0.85, s * self.sun[2] + b * 0.65], -1)
        c = np.clip(0.03 + c * 0.97, 0, 1)
        bl = block / 15
        keep = 1 + ((0.04 + 0.96 * bl ** 1.5) - 1) * self.n
        c = c * keep[..., None]
        w = np.where((block > 0) & (block < 15), bl * self.n, 0)
        if self.crimson:
            c = c * np.stack([1 - 0.56 * w * self.cold, (1 - 0.38 * w * self.fires) * (1 - 0.26 * w * self.cold), 1 - 0.45 * w * self.fires], -1)
        if self.dead:
            c = c * np.stack([1 - 0.45 * w, 1 - 0.08 * w, np.ones_like(w)], -1)
        return c


# ---------------------------------------------------------------- everything there is to draw


HIM = {'taco_vendor': 1.5, 'papon_boss': 1.5, 'papon_ascended': 2.0, 'papon_muertos': 2.25}
ROLES = [('requinto', 1.12, 1.22), ('trumpet', 1.0, 1.02), ('trumpet', 1.28, 0.92), ('trumpet', 0.9, 1.16), ('violin', 1.04, 1.06), ('violin', 0.9, 1.22), ('violin', 1.3, 0.96),
         ('guitar', 1.1, 1.0), ('vihuela', 0.94, 0.94), ('guitarron', 1.46, 1.1), ('maraca', 1.06, 1.08), ('maraca', 0.92, 1.2), ('maraca', 1.22, 0.98)]
INSTRUMENTS = ['guitar', 'vihuela', 'guitarron', 'trumpet', 'violin', 'requinto', 'maraca', 'hand_mic']
HATS = ['sombrero', 'cap', 'foam_hat']
PROPS = {1: ['foam_finger'], 2: ['flag'], 3: ['maraca_r', 'maraca_l']}
SKINS = np.array([[1, 1, 1], [0.84, 0.68, 0.52], [1, 0.74, 0.68], [1, 0.96, 0.84], [0.8, 0.64, 0.84], [0.9, 0.8, 0.62]])
STEVE = [('head', [-4, 24, -4], [8, 8, 8], [0, 0]), ('hat', [-4, 24, -4], [8, 8, 8], [32, 0]), ('body', [-4, 12, -2], [8, 12, 4], [16, 16]), ('arm_r', [-8, 12, -2], [4, 12, 4], [40, 16]),
         ('arm_l', [4, 12, -2], [4, 12, 4], [32, 48]), ('leg_r', [-4, 0, -2], [4, 12, 4], [0, 16]), ('leg_l', [0, 0, -2], [4, 12, 4], [16, 48])]


class Stock:
    """Everything loaded, once for all the pictures of a run (the workers share it)."""

    @staticmethod
    def obj(name, a):
        """A forge:obj item of ours as quads about its middle: P (blocks), UV (texels), its texture's id."""
        tex = F.Tex.papon('textures/item/%s.png' % name)
        v, vt, f = [], [], []
        for l in open(os.path.join(F.ASSETS, 'models/item/%s.obj' % name)):
            w = l.split()
            if w and w[0] == 'v':
                v.append([float(x) - .5 for x in w[1:4]])
            elif w and w[0] == 'vt':
                vt.append([float(w[1]) * tex.shape[1], (1 - float(w[2])) * tex.shape[0]])
            elif w and w[0] == 'f':
                q = [x.split('/') for x in w[1:]]
                f.append((q + q[-1:])[:4])
        v, vt = np.array(v), np.array(vt)
        return v[[[int(c[0]) - 1 for c in q] for q in f]], vt[[[int(c[1]) - 1 for c in q] for q in f]], a.add('obj/' + name, tex)

    def __init__(self, names):
        self.atlas = a = R.Atlas()
        want = set()
        for n in names:
            want |= {{'truck': 'truck', 'open': 'truck', 'salt': 'field'}.get(n, 'papa')} | ({'muertos'} if n in ('guardian', 'death') else {'soul'} if n == 'open' else set())
        if 'field' in want:
            json.dump(json.load(open(os.path.join(OUT, 'set_truck.json'))), open(os.path.join(OUT, 'set_field.json'), 'w'))
        ruin = next((SCENES[n][0]['ruin'] for n in names if n in SCENES and 'ruin' in SCENES[n][0]), None)
        self.lost = {'muertos': {tuple(q[:3]): (q[3], q[4]) for q in np.array(ruin['blocks']).reshape(-1, 5).tolist()}} if ruin else {}
        self.sets = {n: Set(n, a, ruin if n == 'muertos' else None) for n in want}
        for n, s in self.sets.items():
            s.key = n
        self.rigs, self.tex, self.glow = {}, {}, {}
        for geo, anims in (('taco_vendor', 'papon_npc'), ('papon_boss', 'papon_boss'), ('papon_ascended', 'papon_boss'), ('papon_muertos', 'papon_boss'), ('mariachi', 'mariachi'),
                           ('wandering_papon', 'wandering_papon'), ('salsa_dancer', 'salsa_dancer'), ('arena_fan', 'mariachi'), ('caravan', 'caravan'), ('skyline', 'caravan')):
            self.rigs[geo] = F.Rig(geo, geo, anims, a)
        if 'death' in names:
            # what it did to him, and to the man who holds him (client/Wounds); the hand off the end of that arm
            for geo, tag, sets in (('papon_muertos', 'hurt', ('him',)), ('papon_ascended', 'hurt', ('him',)), ('mariachi', 'tears', ()), ('mariachi', 'red', ('red',))):
                self.rigs[geo + ' ' + tag] = wounded(F.Rig(geo, geo, 'papon_boss' if geo.startswith('papon') else 'mariachi', a), sets)
            ink = json.load(open(os.path.join(F.ASSETS, 'meshes/wounds.json')))
            self.inks = [[v * 256 for v in ink[n][0][-2:]] for n in ('ink_film', 'ink_tear', 'ink_glint')]
            self.lens = np.asarray(Image.open(os.path.join(F.ASSETS, 'textures/misc/lens_blood.png')).convert('RGBA'), np.float32) / 255
        for t in ('papon_boss_baked', 'mariachi_muertos', 'arena_fan_muertos', 'salsa_dancer_0', 'salsa_dancer_1', 'salsa_dancer_2', 'salsa_dancer_3', 'potato_flag', 'potato_flag_muertos'):
            self.add(t)
        for t in ('papon_boss', 'papon_boss_baked', 'papon_ascended', 'papon_muertos'):
            self.glows(t)
        for k in ('ouros', 'boros'):
            for p in ('head', 'body'):
                self.add('serpent_%s_%s' % (k, p))
                self.add('serpent_%s_%s_glow' % (k, p))
        self.tale = {os.path.basename(f)[12:-5]: F.Mesh(os.path.basename(f)[7:-5], a, ('coal', 'dapple')) for f in glob.glob(os.path.join(F.ASSETS, 'meshes/finale_tale_*.json'))}
        if 'open' in names:
            self.add('papon_boss_ghost')
        if {'death', 'open', 'guardian'} & set(names):
            self.tale.update({os.path.basename(f)[:-5]: F.Mesh(os.path.basename(f)[7:-5], a) for f in glob.glob(os.path.join(F.ASSETS, 'meshes/finale_end_*.json'))})
        self.head = self.obj('fx_ignis_head', a)
        self.throne = F.Mesh('end_throne', a)
        self.black = a.add('black_smoke', F.Tex.papon('textures/entity/black_smoke.png'))
        self.props = {n: F.Mesh(n, a) for n in ('god_tumbleweed', 'god_bumper')}
        self.cars = {n: F.Mesh(n, a, file='meshes/%s.json' % n) for n in ('caravan', 'skyline')}
        raw = json.load(open(os.path.join(F.ASSETS, 'meshes/skyline.json')))         # its wheels turn (GodScene.steer, spun)
        joint = np.array(raw['joints']).reshape(-1, 2)[np.array(raw['indices']).reshape(-1, 4)[:, 0], 0]
        self.wheels = [(joint == raw['bones'].index(b), 'f' in b[-2:-1], np.array([-14.6 if b[-1] == 'l' else 14.6, 6.5, -27.0 if b[-2] == 'f' else 27.0]) / 16)
                       for b in raw['bones'] if b.startswith('wheel_') or b.startswith('steer_f')]
        self.moon = a.add('moon', F.Tex.papon('textures/environment/muertos_moon.png'))
        bone = np.array(F.Tex.papon('textures/environment/potato_moon_phases.png'))[:128, :128].copy()           # (added on in the game: its black is see-through)
        full = 1 if bone.max() <= 1 else 255
        bone[..., 3] = np.clip(bone[..., :3].max(-1).astype(float) * 4, 0, full).astype(bone.dtype)
        self.moon0 = a.add('moon0', bone)
        self.throat = a.add('throat', F.Tex.papon('textures/environment/muertos_throat.png'))
        self.white = a.add('white', np.ones((1, 1, 4), np.float32))
        st = asset('minecraft:entity/player/wide/steve', 'textures', '.png')
        if st:
            from io import BytesIO
            self.tex['steve'] = a.add('steve', np.asarray(Image.open(BytesIO(st)).convert('RGBA'), np.float32) / 255)
            faces = [f for _, o, s, uv in STEVE for f in F.cube_faces({'origin': o, 'size': s, 'uv': uv, 'inflate': 0.5 if _ == 'hat' else 0})]
            self.steve = np.array([p for p, _ in faces]), np.array([u[[1, 0, 3, 2]] for _, u in faces])        # (cube_faces has every picture the other way round)
        a.bake()
        self.font = {}

    def add(self, name):
        self.tex[name] = self.atlas.add(name, F.Tex.papon('textures/entity/%s.png' % name))

    def glows(self, name):
        """A texture without what glows, and what glows alone."""
        base = F.Tex.papon('textures/entity/%s.png' % name)
        f = os.path.join(F.ASSETS, 'textures/entity/%s_glowmask.png' % name)
        if not os.path.exists(f):
            self.tex[name] = self.atlas.add(name, base)
            return
        g = F.Tex.papon('textures/entity/%s_glowmask.png' % name)
        on = g[..., 3] > 0.05
        rest, only = base.copy(), base.copy()
        rest[on, 3] = 0
        only[~on] = 0
        only[on, 3] = 1
        self.tex[name] = self.atlas.add(name + ' rest', rest)
        self.glow[name] = self.atlas.add(name + ' glow', only)


def wounded(rig, sets):
    """The rig with those of meshes/wounds.json on it."""
    P, UV, bone = list(rig.P0), list(rig.UV), list(rig.bone)
    if 'him' in sets:
        f = rig.index['fore_r']
        at = [i for i, b in enumerate(bone) if b == f][-6:]                 # (its last box: the fist)
        P, UV, bone = ([v for i, v in enumerate(q) if i not in at] for q in (P, UV, bone))
    side = 512 if 'him' in sets else 256
    for name in sets:
        for b, x, y, z, sx, sy, sz, u, v in json.load(open(os.path.join(F.ASSETS, 'meshes/wounds.json')))[name]:
            ink = {'uv': [u * side, v * side], 'uv_size': [0, 0]}
            for p, uv in F.cube_faces({'origin': [x, y, z], 'size': [sx, sy, sz], 'uv': {n: ink for n in ('north', 'south', 'east', 'west', 'up', 'down')}}):
                P.append(p), UV.append(uv), bone.append(rig.index[b])
    rig.P0, rig.UV, rig.bone = np.array(P), np.array(UV, float), np.array(bone, np.int64)
    return rig


def k_ghost(stock):
    return stock.tex['papon_boss_ghost']


class Canvas(F.Canvas):
    """The picture being drawn, on the processor (fight_gpu.Canvas has the same, on the GPU)."""

    def gradient(self, low, top):
        ys, xs = np.mgrid[0:self.H, 0:self.W]
        d = self.f[None, None] + ((xs + 0.5 - self.W / 2) / self.focal)[..., None] * self.r - ((ys + 0.5 - self.H / 2) / self.focal)[..., None] * self.u
        up = np.clip(d[..., 1] / np.linalg.norm(d, axis=-1), 0, 1)[..., None] ** 0.6
        self.color[:] = low * (1 - up) + top * up

    def mix(self, rgb, n): self.color[:] = self.color * (1 - n) + np.asarray(rgb) * n
    def far(self): self.depth[:] = 1e9
    def glows(self, at, r, rgb, alpha): R.glows(at, r, rgb, alpha, self.eye, self.r, self.u, self.f, self.focal, self.color, self.depth)

    def stands(self, P, UV, tid, tint, turn, at, light, shaded=True):
        """The same quads for many of them: each turned (3 x 3), put somewhere, in the light there."""
        n, nf = len(at), len(P)
        W = np.ascontiguousarray((np.einsum('sij,qkj->sqki', turn, P) + at[:, None, None]).reshape(-1, 4, 3))
        c = np.repeat(light, nf, 0) * np.tile(tint, (n, 1))
        self.quads(W, np.tile(UV, (n, 1, 1)), tid, c * (0.4 + 0.6 * R.shades(W))[:, None] if shaded else c)

    def set(self, s, light, now):
        for a, z, box in s.chunks:
            if self.unseen(box):
                continue
            q = slice(a, z)
            if s.moves[q].any():
                w = s.W[q]
                q = a + np.flatnonzero(((now < w[:, 0]) | (now >= w[:, 1])) & (now >= w[:, 2]) & (now < w[:, 3]))
                if not len(q):
                    continue
            L = s.L[q]
            self.quads(s.P[q], s.UV[q], s.T[q], light.rgb(L[..., 0], L[..., 1]) * s.S[q])

    def mark(self, what):
        if what == 'before':
            self.before = self.depth.copy()
        elif what == 'him':
            self.him = np.where(self.depth < self.before - 1e-6, self.depth, np.inf)
        else:
            self.over = self.depth.copy()

    def finish(self, pic, black=False):
        c = np.clip(self.color if black else pic.grade(), 0, 1)
        b = int(self.H * BAR)
        c[:b] = c[self.H - b:] = 0
        n = [1, 0, 0, 0]
        if not black:
            z, him = self.over[b:-b], self.him[b:-b]
            seen, over = np.isfinite(him) & (him < 1e8), z < him - 0.02
            n = [z.size, seen.sum(), (over & seen).sum(), (over & (z < (1.3 if 'him' in pic.fr['show'] else 0.6))).sum()]
        return np.asarray(Image.fromarray((c * 255).astype(np.uint8)).resize((self.W // AA, self.H // AA), Image.BOX)), n


class Picture:
    BAR = BAR

    def __init__(self, stock, scene, fr, poses, W, H):
        self.k, self.scene, self.fr = stock, scene, fr
        self.W, self.H = W, H
        self.cv = fight_gpu.Canvas(W, H, fr['eye'], fr['aim'], fr['fov'], fr['roll'], stock.atlas, W // AA) if GPU else Canvas(W, H, fr['eye'], fr['aim'], fr['fov'], fr['roll'], stock.atlas)
        self.light = Light(fr)
        self.poses = poses
        name = scene['scene']
        self.set = stock.sets['soul' if name == 'open' and fr['tick'] >= BEATS['open.light'] else 'truck' if name in ('truck', 'open') else 'field' if name == 'salt' else 'muertos' if fr['dead'] else 'papa']

    # ---- pieces

    def lits(self, at, least=0):
        s = self.set
        c = np.floor(at - s.off).astype(int) - s.lo
        out = ((c < 0) | (c >= s.solid.shape)).any(1)
        c[out] = 0
        up = s.solid[tuple(c.T)] & ~out
        c[up, 1] = np.minimum(c[up, 1] + 1, s.solid.shape[1] - 1)
        sky, block = np.where(out, 15.0, s.sky[tuple(c.T)]), np.where(out, 0.0, s.block[tuple(c.T)])
        return self.light.rgb(sky, np.maximum(block, least))

    def lit(self, at, least=0):
        s, b = self.set.level(at)
        return self.light.rgb(s, max(b, least))

    def rig(self, geo, who, at, yaw, scale, tid=None, hidden=(), least=0, glow=None, bright=False, only=None, gold=None, aura=0, extra=None):
        g = self.poses.get(self.fr['time'], who)
        if g is None:
            return
        rig = self.k.rigs[geo]
        M, vis = rig.pose_game(*g, hidden)
        E = F.T(*at) @ F.Ry(180 - yaw)
        E = E @ (np.diag([scale[0], scale[1], scale[0], 1.0]) if np.ndim(scale) else F.S(scale))
        P, UV, shade = rig.world(E, M, vis)
        if extra and vis[rig.index['body']]:
            # what runs down his face (client/Tears)
            C = [(p, uv) for x, y, z, w, h, d, k in extra for ink in [{'uv': self.k.inks[int(k)], 'uv_size': [0, 0]}]
                 for p, uv in F.cube_faces({'origin': [x, y, z], 'size': [w, h, d], 'uv': {n: ink for n in ('north', 'south', 'east', 'west', 'up', 'down')}})]
            Q, _, _ = R.skin(E @ F.S(1 / 16), M, vis, np.array([c[0] for c in C]), np.full(len(C), rig.index['body'], np.int64), -1.0)
            P, UV, shade = np.ascontiguousarray(np.concatenate([P, Q])), np.concatenate([UV, np.array([c[1] for c in C], float)]), np.concatenate([shade, np.full(len(Q), 1.0)])
        if only:
            idx = R.skin(E, M, vis, rig.P0, rig.bone, -1.0)[1]
            keep = np.array([rig.names[b].startswith(only) for b in rig.bone[idx]])
            P, UV, shade = np.ascontiguousarray(P[keep]), np.ascontiguousarray(UV[keep]), np.ascontiguousarray(shade[keep])
        c = np.ones(3) if bright or self.fr.get('ghost') and who.startswith('him') else self.lit((at[0], at[1] + 0.8, at[2]), least)
        rgb = np.clip((0.35 + 0.65 * shade)[:, None] * c, 0, 1)
        ember = np.array(self.fr['ember'], float) if who.startswith('him') and 'ember' in self.fr else np.ones(3)          # (BossRenderer.dim)
        rgb = rgb * ember
        got = np.ones(len(P))
        if gold:
            # the gold has got this far (BossRenderer.renderCubesOfBone)
            of = R.skin(E, M, vis, rig.P0, rig.bone, -1.0)[1]
            got = np.array([1.0 if n.startswith('p3_guitar') else next((v for b, v in gold.items() if n.startswith(b)), gold['body']) for n in rig.names])[rig.bone[of]]
            rgb = rgb * (np.array([0.9, 0.84, 0.8]) + got[:, None] * np.array([0.1, 0.16, 0.2]))
        if self.fr.get('ghost') and who.startswith('him'):
            self.cv.quads(P, UV, k_ghost(self.k), rgb, R.BLENDZ, 0.88)                  # (BossRenderer.GHOST_ALPHA)
            return E, M
        self.cv.quads(P, UV, rig.tid if tid is None else tid, rgb)
        if aura:
            mid = np.array([at[0], at[1] + 0.9 * (scale if np.ndim(scale) == 0 else scale[0]), at[2]])
            for grow, k in ((1.07, 1.0), (1.16, 0.6)):
                self.cv.quads(np.ascontiguousarray(mid + (P - mid) * grow), UV, self.k.white, (got * min(1, aura))[:, None] * np.array([0.23, 0.155, 0.02]), R.ADD, k)
        if glow is not None:
            self.cv.quads(P, UV, glow, np.ones((len(P), 3)) * ember)
        if who.startswith('him') and self.fr.get('green'):
            mid = np.array([at[0], at[1] + 0.9 * scale, at[2]])
            for grow, q in ((1.07, 1.0), (1.16, 0.6)):
                self.cv.quads(np.ascontiguousarray(mid + (P - mid) * grow), UV, self.k.white, np.ones((len(P), 3)) * np.array([0.05, 0.24, 0.10]) * self.fr['green'], R.ADD, q)
        return E, M

    def disc(self, at, r, rgb, alpha=1.0):
        self.cv.glows(np.array([at], float), np.array([r], float), np.array([rgb], float), np.array([alpha], float))

    # ---- the picture

    def sky(self):
        cv, n, fr = self.cv, self.fr.get('night', 0), self.fr
        cv.gradient(SKY_LOW, SKY_TOP)
        if fr.get('dusk'):
            for (P, rgb, al), on in zip(dusk()['layers'], (1.0 if fr.get('dark', 0) < 1 else 0.0, fr.get('dark', 0))):
                for i in (1, -1) if on > 0 else ():
                    cv.quads(np.ascontiguousarray(P[:, ::i] * 90 + cv.eye), np.zeros((len(P), 4, 2)), self.k.white, np.ascontiguousarray(rgb[:, ::i]), R.BLEND, np.ascontiguousarray(al[:, ::i] * on))
            cv.far()
        n = min(1, n * (1 - 0.72 * fr.get('dark', 0) * fr.get('dusk', 0)) * 1.1)
        cv.mix([0.012, 0.014, 0.03], n)
        if fr.get('moonlit', 0):
            m = np.array(fr['moon'], float) - cv.eye
            away = np.linalg.norm(m)
            m /= away
            r = np.cross(m, [0, 1, 0])
            r /= np.linalg.norm(r)
            u = np.cross(r, m)
            if fr.get('moonstands'):
                # (GuardianScene.moonStands: there, square to the middle of the sand, and as big as it is)
                big = fr['moonstands'] / max(30, away)
                r, u = np.array([big, 0, 0]), np.array([0, math.cos(math.radians(38)), math.sin(math.radians(38))]) * big
            q = np.array([[m * 90 + r * a * 15 + u * b * 15 + cv.eye for a, b in ((-1, 1), (1, 1), (1, -1), (-1, -1))]])
            tid = self.k.moon0 if fr.get('bone') else self.k.moon
            im = self.k.atlas.info[tid]
            uv = np.array([[(0, 0), (im[1], 0), (im[1], im[2]), (0, im[2])]], float)
            if fr['moonlit'] == 2:
                self.disc(m * 90 + cv.eye, 34, (0.35, 0.45, 0.6), 0.5)
            if fr.get('moonface'):
                # its mouth is open (client/MoonFace): pieces of its picture, back to front
                px = 15 * 1.05 / 128
                for throat, x0, y0, x1, y1, u0, v0, u1, v1 in fr['moonface']:
                    one = self.k.throat if throat else self.k.moon
                    _, w, h = self.k.atlas.info[one]
                    P = np.array([[m * 90 + r * (x - 128) * px + u * (128 - y) * px + cv.eye for x, y in ((x0, y0), (x1, y0), (x1, y1), (x0, y1))]])
                    cv.quads(P, np.array([[(u0 * w, v0 * h), (u1 * w, v0 * h), (u1 * w, v1 * h), (u0 * w, v1 * h)]], float) * [1, 1], one, np.ones((1, 3)), R.BLEND)
            else:
                cv.quads(q, uv, tid, np.ones((1, 3)) * ((1.35 if fr.get('bone') else 1) if fr['moonlit'] == 2 else 0.12), R.BLEND)
            cv.far()

    def stage(self):
        s, cv = self.set, self.cv
        cv.set(s, self.light, self.fr.get('ruin', -1))
        if fr_throne := self.fr.get('throne'):
            m = self.k.throne
            P = np.ascontiguousarray(m.P + fr_throne)
            cv.quads(P, m.UV, m.tid[''], (0.4 + 0.6 * R.shades(P))[:, None] * self.lit(np.array(fr_throne) + [0, 2.5, 1], 8))
        dead = s.name == 'muertos'
        tid = self.k.tex.get('potato_flag_muertos' if dead else 'potato_flag')
        w0, h0 = self.k.atlas.info[tid][1:]
        lost = self.k.lost.get(s.name, {})
        for x, y, z, kind, phi in s.flags:
            if (int(x), int(y), int(z)) in lost and lost[int(x), int(y), int(z)][0] <= self.fr.get('ruin', -1) < lost[int(x), int(y), int(z)][1]:
                continue
            if int(kind) & 15 > 2 or kind > 31:
                continue
            w, h, top, off = [(4.2, 2.4, 1.0, 0.62), (2.8, 1.6, 0.0, 0.62), (7.0, 4.0, 1.6, 0.54)][int(kind) & 15]
            n, r = np.array([math.cos(phi), 0, math.sin(phi)]), np.array([math.sin(phi), 0, -math.cos(phi)])
            c = np.array([x + 0.5, y + top, z + 0.5]) + n * (off + 0.03)
            q = np.array([[c - r * w / 2, c + r * w / 2, c + r * w / 2 - [0, h, 0], c - r * w / 2 - [0, h, 0]]])
            cv.quads(q, np.array([[(0, 0), (w0, 0), (w0, h0), (0, h0)]], float), tid, [self.lit(c + n) * 0.95])

    def fans(self):
        fr, sc = self.fr, self.scene
        if 'fans' not in fr:
            return
        rig, cv = self.k.rigs['arena_fan'], self.cv
        seats = every = np.array(sc['seatsDead' if fr['dead'] else 'seats'], float).reshape(-1, 5)
        whose = np.arange(len(seats))
        d = seats[:, :3] + [0, 0.8, 0] - cv.eye
        z = d @ cv.f
        tx, ty = self.W / 2 / cv.focal, self.H / 2 / cv.focal
        there = (z > 0.3) & (np.abs(d @ cv.r) < tx * z + 1.5) & (np.abs(d @ cv.u) < ty * z + 1.5)
        seats, whose = seats[there], whose[there]
        if not len(seats):
            return
        him = np.array(fr.get('look') or fr['him'][:3], float)
        want = np.degrees(np.arctan2(him[2] - seats[:, 2], him[0] - seats[:, 0])) - 90
        turn = np.clip((want - seats[:, 3] + 180) % 360 - 180, -42, 42)
        ids = np.abs(seats[:, 4].astype(np.int64)) % len(fr['fans'])
        spin = np.zeros(len(seats))
        if 'ruin' in fr and 'ruin' in sc:            # (boss/Ruin.thrown)
            seats, up = seats.copy(), np.ones(len(seats), bool)
            of = {int(q[0]): q[1:] for q in np.array(sc['ruin']['seats']).reshape(-1, 4)}
            for i, w in enumerate(whose):
                if int(w) not in of or not of[int(w)][0] <= fr['ruin'] < of[int(w)][1]:
                    continue
                d, r = fr['ruin'] - of[int(w)][0] if fr['ruin'] < 10000 else 999, of[int(w)][2] / 1009
                far = math.hypot(seats[i, 0], seats[i, 2])
                seats[i, :3] += np.array([-seats[i, 0] / far * (.16 + .34 * r) * d, (.95 - .5 * r) * d - .030 * d * d, -seats[i, 2] / far * (.16 + .34 * r) * d])
                up[i], spin[i] = seats[i, 1] >= 0, d * (9 + 14 * r)
            seats, whose, turn, ids, spin = seats[up], whose[up], turn[up], ids[up], spin[up]
            if not len(seats):
                return
        if 'fanOf' in fr:                            # each his own (FightDraw.fans)
            of = {s: i for i, s in enumerate(fr['fanOf'])}
            ids = np.array([of.get(int(s), -1) for s in whose])
            if 'warrior' in fr:                      # (scene 7: the far ones are the first sixty over again)
                ids = np.where(ids < 0, [of.get(int(q) % 60, -1) for q in np.abs(seats[:, 4].astype(np.int64))], ids)
        n = fr.get('night', 0)
        ix = rig.index
        body = [ix[b] for b in ('body', 'arm_r', 'arm_l', 'leg_r', 'leg_l', 'brow_r', 'brow_l', 'lid_r', 'lid_l') if b in ix]
        flames = []
        alive = np.hypot(seats[:, 0], seats[:, 2] + 46.6) < fr.get('wave', -1)
        for i, p, lives in [(i, p, l) for i, p in enumerate(fr['fans']) for l in ((False, True) if fr.get('wave', -1) > 0 else (False,))]:
            mine = np.flatnonzero((ids == i) & (alive == lives))
            if not len(mine):
                continue
            face = p[27:49] if len(p) > 27 else None
            bare, p = (p[26], p[:26]) if len(p) > 26 else (0, p)
            rootY, yaw, tX, tZ, bS, aRX, aRY, aRZ, aLX, aLY, aLZ, leg, brow, mouth, hat, prop, jersey, skin, size, flame, soul, lean, girl, slide, rr, rl = p if len(p) > 23 else list(p) + [0, 1, 1]
            Ro, Po, Sc = rig.rest.copy(), np.zeros((len(rig.names), 3)), np.ones((len(rig.names), 3))
            for b, r in (('torso', (tX, 0, tZ)), ('arm_r', (aRX, aRY, aRZ)), ('arm_l', (aLX, aLY, aLZ)), ('leg_r', (leg, 0, 0)), ('leg_l', (leg, 0, 0))):
                Ro[ix[b]] += r
            Po[ix['root'], 1] = rootY + 8 * abs(math.sin(math.radians(lean)))
            Ro[ix['root']] += (0, 0, lean)
            Sc[ix['body'], 1] = bS
            Po[ix['arm_r'], 2] = Po[ix['arm_l'], 2] = -slide
            Sc[ix['arm_r'], 1], Sc[ix['arm_l'], 1] = rr, rl
            for b, x in (('flag', aLX), ('maraca_l', aLX), ('maraca_r', aRX)):       # ColiseumCrowdRenderer.hold
                Ro[ix[b], 0] += max(-125, min(0, -180 + .2 * (x + 180) - x)) * (1 - bare)
            hide = np.zeros(len(rig.names), bool)
            hide[ix['rose']], hide[ix['lady']] = True, not girl
            if face:
                # ColiseumCrowdRenderer.face
                by, bt, lip, inn, teeth, tongue, wide, cy, cx, cturn, lid, ex, ey, eye, *tear = face
                Sc[ix['mouth'], 0], Po[ix['lip_low'], 1], Sc[ix['mouth_in'], 1] = wide, lip, inn
                for n_, v in (('teeth', teeth), ('tongue', tongue)):
                    hide[ix[n_]], Sc[ix[n_], 1] = v < .02, v
                for n_, (dy, ln) in zip(('tear_r', 'tear_l', 'drop_r', 'drop_l'), zip(tear[::2], tear[1::2])):
                    hide[ix[n_]], Po[ix[n_], 1], Sc[ix[n_], 1] = ln < .02, dy, ln
                for q, g in (('_r', -1), ('_l', 1)):
                    Po[ix['brow' + q], 1] = by
                    Ro[ix['brow' + q], 2] += -g * bt
                    Po[ix['mouth_corner' + q]] = (g * cx, cy, 0)
                    Ro[ix['mouth_corner' + q], 2] += -g * cturn
                    hide[ix['lid' + q]], Sc[ix['lid' + q], 1] = lid <= 0, lid
                    Po[ix['eye' + q], :2] = ex, ey
                    Sc[ix['eye' + q], :2] = eye
            for h, b in enumerate(HATS):
                hide[ix[b]] = int(hat) != h + 1
                if bare:
                    Po[ix[b]] += (0, -15 * bare + 4 * math.sin(bare * math.pi), -10.5 * bare)
                    Ro[ix[b], 0] += 71.6 * bare
            for q, bs in PROPS.items():
                for b in bs:
                    if b in ix:
                        hide[ix[b]] = int(prop) != q
            if 'jersey' in ix:
                hide[ix['jersey']] = not jersey
            M, vis = R.hierarchy(rig.parent, rig.pivot, Ro, Po, Sc, hide)
            P, idx, _ = R.skin(F.S(size / 16), M, vis, rig.P0, rig.bone, -1.0)
            dead = fr['dead'] and not lives or soul < fr.get('souls', 0)
            tint = np.where(np.isin(rig.bone[idx], body)[:, None], SKINS[int(skin)] if not dead else np.ones(3), 1.0)
            if int(prop) == 2:
                # the flag off the stick's tip
                c = rig.P0[rig.bone == ix['flag']].reshape(-1, 3)
                tip = c[c[:, 1] < c[:, 1].min() + 0.01].mean(0) + [0, 2.5, 0]
                fly, hoist = 14 * np.array([.94, 0, -.34]), np.array([0, 8.0, 0])
                cloth = np.array([(M[ix['flag']] @ np.r_[v, 1])[:3] for v in (tip, tip + fly, tip + fly + hoist, tip + hoist)]) * [-1, 1, 1] * size / 16
                f = self.k.tex['potato_flag_muertos' if dead else 'potato_flag']
                w0, h0 = self.k.atlas.info[f][1:]
            a = np.radians(180 - (seats[mine, 3] + turn[mine] * (1 - min(1, abs(lean) / 20)) + yaw))
            co, si = np.cos(a), np.sin(a)
            Rm = np.zeros((len(mine), 3, 3))
            Rm[:, 0, 0], Rm[:, 0, 2], Rm[:, 2, 0], Rm[:, 2, 2], Rm[:, 1, 1] = co, si, -si, co, 1
            if spin[mine].any():                     # (over and over)
                c, s = np.cos(np.radians(spin[mine])), np.sin(np.radians(spin[mine]))
                Rx = np.zeros((len(mine), 3, 3))
                Rx[:, 0, 0], Rx[:, 1, 1], Rx[:, 2, 2], Rx[:, 1, 2], Rx[:, 2, 1] = 1, c, c, -s, s
                turned = Rm @ Rx
            else:
                turned = Rm
            lt = self.lits(seats[mine, :3] + [0, 0.6, 0], (13 if flame else round(9 - 6 * fr.get('dark', 0))) if n > 0.2 else 0)
            cv.stands(P, rig.UV[idx], self.k.tex['arena_fan_muertos'] if dead else rig.tid, tint, turned, seats[mine, :3] + [0, .8, 0] - turned @ [0, .8, 0] if spin[mine].any() else seats[mine, :3], lt)
            if int(prop) == 2:
                cv.stands(cloth[None], np.array([[(0, 0), (w0, 0), (w0, h0), (0, h0)]], float), f, np.ones((1, 3)), Rm, seats[mine, :3], lt, False)
            if flame:
                flames.append(np.einsum('sij,j->si', Rm, np.array([-0.3, 1.75, 0]) * size) + seats[mine, :3])
        if 'rose' in fr:
            x, y, z, spin, big, turn_, tip = fr['rose']
            hide = np.array([n != 'rose' for n in rig.names])
            M, vis = R.hierarchy(rig.parent, rig.pivot, rig.rest.copy(), np.zeros((len(rig.names), 3)), np.ones((len(rig.names), 3)), hide)
            P, idx, _ = R.skin(F.S(big / 16), M, vis, rig.P0, rig.bone, -1.0)
            (c, s), (e, f), (g, h) = ((math.cos(math.radians(v)), math.sin(math.radians(v))) for v in (spin, turn_, tip))
            Q = np.array([[e, 0, f], [0, 1, 0], [-f, 0, e]]) @ np.array([[g, -h, 0], [h, g, 0], [0, 0, 1]]) @ np.array([[1, 0, 0], [0, c, -s], [0, s, c]])
            P = P @ Q.T + [x, y, z]
            cv.quads(P, rig.UV[idx], rig.tid, np.ones((len(P), 3)) * (0.5 + 0.5 * R.shades(P))[:, None])
        if flames:
            at = np.concatenate(flames)
            for r, rgb, al in ((0.4, (1, 0.5, 0.12), 0.35), (0.12, (1, 0.92, 0.62), 1.0)):
                cv.glows(at, np.full(len(at), r), np.tile(np.array(rgb, float), (len(at), 1)), np.full(len(at), al))

    def himself(self):
        fr, k, n = self.fr, self.k, self.fr.get('night', 0)
        if fr.get('gone'):
            return
        geo, him = fr['rig'], fr['him']
        hurt = geo + ' hurt' if 'warrior' in fr else geo
        arm = ('arm_r', 'fore_r') if fr.get('eyes') == 2 else ('arm_l', 'arm_l_mesh', 'fore_l', 'hand_l', 'hand_blood', 'hand_blood_drop')
        name = geo if fr['form'] in (0, 3, 4) else 'papon_boss_baked'
        scale = fr.get('scale') or {1: 1.5, 2: 1.75}.get(fr['form'], HIM[geo])
        if not fr['pov'] or fr.get('hand'):
            self.rig(hurt, 'him ' + geo, him[:3], him[3], scale, k.tex.get(name), least=15 if n > 0.3 else 0, glow=k.glow.get(name), only=arm if fr['pov'] else None, gold=fr.get('gold') if fr['key'] == 'P3_SERENADE' else None, aura=fr.get('aura', 0))

    def actors(self):
        fr, k, n = self.fr, self.k, self.fr.get('night', 0)
        for i, b in enumerate(fr['band']):
            inst, w, h = ROLES[i]
            hide = [x + e for x in INSTRUMENTS for e in ('', '_floor') if not (x == inst or i >= 10 and x == 'hand_mic') or fr['robbed'] and i == 0 and x == inst]
            hide += [b for b, on in (('bow', inst == 'violin'), ('mic_stand', i == 0 and not fr.get('noStand')), ('shades', i == 0 and not fr.get('bare')), ('chair', i == 9)) if not on]
            self.rig('mariachi' + (' red' if i == 0 and fr.get('red') else ' tears' if fr.get('weep', [0] * 13)[i] else ''), 'band %d' % i, b[:3], b[3], (1.12 * w, 1.12 * h), k.tex['mariachi_muertos'] if fr['bones'][i] else None, hide, (15 if fr.get('lamps') else 14) if n > 0.3 else 0, extra=fr['tears'][i] if fr.get('tears') else None)
        for i, b in enumerate(fr['dancers']):
            if fr['rig'] and self.scene['scene'] in ('truck', 'open'):
                self.rig('wandering_papon', 'small', b[:3], b[3], 1.0)
            else:
                self.rig('salsa_dancer', 'girl %d' % i, b[:3], b[3], 1.6, k.tex['salsa_dancer_%d' % (i % 4)], least=15 if fr.get('lamps') else 10 if n > 0.3 else 0)
        if fr.get('car'):
            c = fr['car']
            rig = k.rigs['skyline' if c[5] == 1 else 'caravan']
            M, vis = rig.pose('', 0)
            P, UV, sh = rig.world(F.T(*c[:3]) @ F.Ry(180 - c[3]), M, vis)
            self.cv.quads(P, UV, rig.tid, (0.4 + 0.6 * sh)[:, None] * self.lit((c[0], c[1] + 1, c[2]), 11 if n > 0.25 else 0))
        if fr.get('god_car'):
            # his car (client/CaravanRenderer): the mesh, and the light it is in
            x, y, z, yaw, pitch, roll, wide, high, deep, sky, glows, lit, steer, front, back = fr['god_car']
            m = k.cars['skyline' if sky else 'caravan']
            E = F.T(x, y, z) @ F.Ry(-yaw) @ F.Rx(pitch) @ F.Rz(roll) @ np.diag([wide, high, deep, 1.0]) @ F.T(0, -0.85, 0) @ F.Ry(180)
            Q = m.P
            if sky and (steer or front or back):
                Q = m.P.copy()
                for of, fore, at in k.wheels:
                    W = F.T(*at) @ (F.Ry(-steer) if fore else np.eye(4)) @ F.Rx(-math.degrees(front if fore else back)) @ F.T(*-at)
                    Q[of] = Q[of] @ W[:3, :3].T + W[:3, 3]
            P = np.ascontiguousarray(Q @ E[:3, :3].T + E[:3, 3])
            self.cv.quads(P, m.UV, m.tid[''], (0.4 + 0.6 * R.shades(P))[:, None] * (np.ones(3) if lit else self.lit((x, y, z), 9)))
            if glows:
                a = math.radians(yaw)
                f, s = np.array([-math.sin(a), 0, math.cos(a)]), np.array([math.cos(a), 0, math.sin(a)])
                for i in range(-3, 4):
                    self.disc(np.array([x, 0.12, z]) + f * i * 0.75, 1.5, (0.55, 0.16, 1.0), 0.5)
                for q in (-1, 1):
                    self.disc(np.array([x, 0.75, z]) + f * 2.35 + s * q * 0.7, 0.5, (0.9, 0.95, 1.0), 0.9)
        if fr.get('thrown'):
            # the requinto end over end (PropRenderer GUITAR): the one off his own rig
            x, y, z, spin = fr['thrown']
            rig = k.rigs['papon_ascended']
            i = [j for j, n in enumerate(rig.names) if n.startswith('p3_guitar')]
            keep = np.isin(rig.bone, i)
            P0 = rig.P0[keep]
            mid = (P0.reshape(-1, 3).min(0) + P0.reshape(-1, 3).max(0)) / 2
            E = F.T(x, y, z) @ F.Ry(180) @ F.Rx(spin) @ F.S(1.9 / 16)
            P = np.ascontiguousarray((P0 - mid) @ E[:3, :3].T + E[:3, 3])
            self.cv.quads(P, rig.UV[keep], rig.tid, (0.5 + 0.5 * R.shades(P))[:, None] * np.ones(3))
        for p in fr.get('props') or []:
            m, E = k.props[p[0].replace('finale_', '')], np.array(p[1:], float).reshape(4, 4).T
            P = np.ascontiguousarray(m.P @ E[:3, :3].T + E[:3, 3])
            self.cv.quads(P, m.UV, m.tid[''], (0.4 + 0.6 * R.shades(P))[:, None] * self.lit(E[:3, 3] + [0, 0.5, 0], 11))
        if hasattr(k, 'steve') and 'yourself' in fr:
            self.yourself(fr['yourself'])
        if hasattr(k, 'steve') and fr['seen']:
            y = fr['you']
            E = F.T(*y[:3]) @ F.Ry(180 - y[3]) @ F.S(0.9375 / 16) @ F.MIR
            body = k.steve[0].copy()
            if fr.get('head'):
                H = F.T(0, 24, 0) @ F.Ry(fr['head'][0]) @ F.Rx(-fr['head'][1]) @ F.T(0, -24, 0)          # the head and the hat: the first two boxes
                body[:12] = body[:12] @ H[:3, :3].T + H[:3, 3]
            for d in [(0, 0, 0)] + fr.get('doubles', []):
                P = body @ E[:3, :3].T + E[:3, 3] + np.array(d)
                self.cv.quads(P, k.steve[1], k.tex['steve'], (0.4 + 0.6 * R.shades(np.ascontiguousarray(P)))[:, None] * self.lit((y[0], y[1] + 1, y[2]), 7 if n > 0.3 else 0))

    def yourself(self, y):
        # client/EndPose: the vanilla player's model, its parts turned about their own joints
        k, P = self.k, self.k.steve[0].copy()
        x, up, z, yaw, head, pitch, drop, lean = y[:8]
        turns = [((0, 0, 0), (pitch, head, 0), (0, 12)), ((-5, 2, 0), y[8:11], (18, 24)), ((5, 2, 0), y[11:14], (24, 30)),
                 ((-1.9, 12, 0), (y[14], 9 if y[14] < -60 and y[15] < -60 else 0, 0), (30, 36)), ((1.9, 12, 0), (y[15], -9 if y[14] < -60 and y[15] < -60 else 0, 0), (36, 42))]
        P[..., 1] = 24 - P[..., 1]
        for pv, r, (a, b) in turns:
            q = [math.radians(v) for v in r]
            cx, sx, cy, sy, cz, sz = math.cos(q[0]), math.sin(q[0]), math.cos(q[1]), math.sin(q[1]), math.cos(q[2]), math.sin(q[2])
            M = np.array([[cz, -sz, 0], [sz, cz, 0], [0, 0, 1]]) @ np.array([[cy, 0, sy], [0, 1, 0], [-sy, 0, cy]]) @ np.array([[1, 0, 0], [0, cx, -sx], [0, sx, cx]])
            P[a:b] = (P[a:b] - pv) @ M.T + pv
        P[..., 1] = 24 - P[..., 1]
        E = F.T(x, up - drop, z) @ F.Ry(180 - yaw) @ F.Rx(-lean) @ F.S(0.9375 / 16) @ F.MIR
        P = np.ascontiguousarray(P @ E[:3, :3].T + E[:3, 3])
        self.cv.quads(P, k.steve[1], k.tex['steve'], np.full((len(P), 3), .07) if self.fr.get('warrior') else (0.4 + 0.6 * R.shades(P))[:, None] * self.lit((x, up + 1, z), 7 if self.fr.get('night', 0) > 0.3 else 0))

    def serpents(self, geo):
        for name, at, n in self.fr.get('geo', []):
            q = np.frombuffer(geo[at:at + n * 80], '<f4').reshape(n, 4, 5).astype(float)
            tid = self.k.tex[name]
            _, w, h = self.k.atlas.info[tid]
            P, UV = np.ascontiguousarray(q[..., :3]), q[..., 3:] * [w, h]
            self.cv.quads(P, UV, tid, (0.55 + 0.45 * R.shades(P))[:, None] * (np.full(3, .16) if self.fr.get('warrior') else np.ones(3)))
            self.cv.quads(P + (self.cv.eye - P) * 1e-3, UV, self.k.tex[name + '_glow'], np.ones((n, 3)), R.ADD, 0.8)

    def portals(self):
        # the smoke they come out of (SkySerpentRenderer.smoke): puffs turned to the camera
        ps = np.array(self.fr.get('portals') or [], float)
        if not len(ps):
            return
        cv = self.cv
        ps = ps[np.argsort(-((ps[:, :3] - cv.eye) @ cv.f))]
        _, w, h = self.k.atlas.info[self.k.black]
        c, s = np.cos(ps[:, 4]), np.sin(ps[:, 4])
        q = np.stack([ps[:, :3] + ps[:, 3:4] * ((a * c - b * s)[:, None] * cv.r + (a * s + b * c)[:, None] * cv.u) for a, b in ((-1, 1), (-1, -1), (1, -1), (1, 1))], 1)
        uv = np.tile(np.array([(0, 0), (0, h - .01), (w - .01, h - .01), (w - .01, 0)], float), (len(ps), 1, 1))
        for i in range(len(ps)):
            for d in (1, -1):
                cv.quads(np.ascontiguousarray(q[i:i + 1, ::d]), np.ascontiguousarray(uv[i:i + 1, ::d]), self.k.black, np.ones((1, 3)) * ps[i, 5], R.BLEND, ps[i, 6])

    def ignis(self):
        # his head: in his fist (client/BossRenderer.ignisHead), or thrown (client/PropRenderer, IGNIS_HEAD)
        fr = self.fr
        if not fr.get('ignis') or fr.get('pov'):
            return
        P, UV, tid = self.k.head
        rot = lambda a, i, j: (lambda m: (m.__setitem__((i, i), math.cos(a)), m.__setitem__((j, j), math.cos(a)), m.__setitem__((i, j), -math.sin(a)), m.__setitem__((j, i), math.sin(a)), m)[-1])(np.eye(3))
        if 'ignisLies' in fr:
            drop = fr['ignisLies']
            M, q = rot(math.radians(-(fr.get('ignisYaw', fr['him'][3]) + 160)), 2, 0) @ rot(math.radians(14 * (1 - drop)), 0, 1) * 1.5, P + [0, 0.5 - 0.7 * drop - .0, 0]
        else:
            M, q = rot(math.radians(180 - fr['him'][3]), 2, 0) @ rot(math.radians(fr.get('ignisTurn', 0)), 1, 2) * 1.25, P - [0, .23, 0]
        W = np.ascontiguousarray(q @ M.T + np.array(fr['ignis'][:3], float))
        self.cv.quads(W, UV, tid, (0.55 + 0.45 * R.shades(W))[:, None] * np.ones(3))

    def memories(self):
        # client/TaleFx: the meshes a scene stands there
        if 'things' not in self.fr:
            return
        things, many = self.fr['things'], {}
        for p in things:
            if p[1] > 0.99 and p[0].startswith('finale_end_'):
                many.setdefault(p[0], []).append(p[2:])
        for n, ms in many.items():
            m, E = self.k.tale[n], np.array(ms, float).reshape(-1, 4, 4).transpose(0, 2, 1)
            P = np.ascontiguousarray((np.einsum('tij,qkj->tqki', E[:, :3, :3], m.P) + E[:, None, None, :3, 3]).reshape(-1, 4, 3))
            self.cv.quads(P, np.tile(m.UV, (len(E), 1, 1)), m.tid[''], (np.ones(len(P)) if n in ('finale_end_sun', 'finale_end_moon') else 0.4 + 0.6 * R.shades(P))[:, None] * np.ones(3))
        for p in things:
            if p[0] in many and p[1] > 0.99:
                continue
            name, _, skin = p[0].replace('finale_tale_', '').partition('@')              # (TaleFx: mesh@its other picture)
            m, E = self.k.tale[name], np.array(p[2:], float).reshape(4, 4).T
            P = np.ascontiguousarray(m.P @ E[:3, :3].T + E[:3, 3])
            c = (0.4 + 0.6 * R.shades(P))[:, None] * np.ones(3)
            if p[1] > 0.99:
                self.cv.quads(P, m.UV, m.tid[skin], c)
            else:
                self.cv.quads(P, m.UV, m.tid[skin], c, R.BLEND, p[1])

    def paper(self, geo):
        """client/AuraFx's: paper, ribbons, flowers, the sparks' hearts (things, not light); its light is kept for lights()."""
        if 'bulk' not in self.fr:
            return
        at, p, q, g, h = self.fr['bulk']
        take = lambda n, k, a: np.frombuffer(geo[a:a + n * k * 4], '<f4').reshape(n, k).astype(float)
        a = take(p, 15, at)
        # (with whatever else the scene has of either: client/TaleFx's)
        was = self.fr.get('fx') or {}
        with_ = lambda k, x: np.concatenate([x, np.pad(np.array(was[k], float), ((0, 0), (0, x.shape[1] - len(was[k][0]))))]) if was.get(k) else x
        self.fx = {'quads': with_('quads', take(q, 18, at + p * 60)), 'glows': with_('glows', take(g, 8, at + p * 60 + q * 72)), 'flames': take(h, 16, at + p * 60 + q * 72 + g * 32)}
        if p:
            P = a[:, :12].reshape(-1, 4, 3)
            for w in (P, np.ascontiguousarray(P[:, ::-1])):
                self.cv.quads(w, np.zeros((p, 4, 2)), self.k.white, np.minimum(a[:, 12:15], 1))

    def lights(self):
        fr, n = self.fr, self.fr.get('night', 0)
        if fr.get('spot') and n > 0.2:
            # his spotlight: a shaft from over the stands down on him
            h = np.array(fr['him'][:3], float)
            top = h + [0, 26, 0]
            q = []
            for i in range(24):
                a, b = 2 * math.pi * i / 24, 2 * math.pi * (i + 1) / 24
                A, B = np.array([math.cos(a), 0, math.sin(a)]), np.array([math.cos(b), 0, math.sin(b)])
                q.append([top + A * 0.6, top + B * 0.6, h + B * 3.4 + [0, 0.05, 0], h + A * 3.4 + [0, 0.05, 0]])
            al = np.tile(np.array([0.02, 0.02, 0.09, 0.09]) * n, (24, 1))
            self.cv.quads(np.array(q), np.zeros((24, 4, 2)), self.k.white, np.ones((24, 3)) * [1, 0.95, 0.8], R.ADD, al)
        f = getattr(self, 'fx', None) or fr.get('fx') or {}
        if len(f.get('flames', ())):
            # fire and smoke: seen through (AuraFx.flame), the farthest first
            a = np.ascontiguousarray(f['flames'])
            self.cv.quads(np.ascontiguousarray(a[:, :12].reshape(-1, 4, 3)), np.zeros((len(a), 4, 2)), self.k.white, np.minimum(a[:, 12:15], 1), R.BLEND, np.ascontiguousarray(np.repeat(a[:, 15:16], 4, 1)))
        if len(f.get('quads', ())):
            a = np.array(f['quads'], float)
            q = a[:, :12].reshape(-1, 4, 3)
            for w in (q, np.ascontiguousarray(q[:, ::-1])):
                back = w is not q
                al = np.stack([a[:, 15], a[:, 15], a[:, 16], a[:, 16]], -1)
                self.cv.quads(w, np.zeros((len(a), 4, 2)), self.k.white, a[:, 12:15], R.ADD, np.ascontiguousarray(al[:, ::-1]) if back else al)
        if len(f.get('glows', ())):
            a = np.array(f['glows'], float)
            self.cv.glows(a[:, :3], a[:, 3], a[:, 4:7], a[:, 7])
        if fr.get('guitar'):
            self.disc(fr['guitar'], 0.5, (0.9, 0.55, 0.2), 0.9)
        if fr.get('smoke') and fr['key'] in ('P4_BOW', 'P4_SERPENTS'):
            self.disc(fr['smoke'], 9, (0.2, 0.1, 0.3), 0.8)

    # ---- over the picture

    def year_line(self):
        """client/YearFx: the season's light, a half each side of where the throne's plane is seen: both, a place on the line, its slope, and whether they are the other way about."""
        a, b = np.array(self.fr['year'], float).reshape(2, 3)
        cv = self.cv
        def seen(p):
            d = np.array(p, float) - cv.eye
            w = d @ cv.f
            return None if w < 0.05 else (self.W / 2 + cv.focal * (d @ cv.r) / w, self.H / 2 - cv.focal * (d @ cv.u) / w)
        p, q, s = seen((0, 0, -30)), seen((0, 20, -47)), seen((-8, 6, -40))
        if p is None or q is None:
            p, q = (self.W / 2, 0), (self.W / 2, self.H)
        return a, b, p[0], p[1], 0 if abs(q[1] - p[1]) < 1e-3 else (q[0] - p[0]) / (q[1] - p[1]), s is not None and s[0] > p[0]

    def year(self):
        a, b, x, y, k, turned = self.year_line()
        ys, xs = np.mgrid[0:self.H, 0:self.W]
        on = np.clip((xs - (x + k * (ys - y))) / (0.024 * self.W) + 0.5, 0, 1)[..., None]
        return a * on + b * (1 - on) if turned else a * (1 - on) + b * on

    def fog(self):
        """The mist, its colour, and how fast it closes."""
        fr, n = self.fr, self.fr.get('night', 0)
        m = fr.get('fog', 0) * (1 - fr['clear'])
        return m, DEAD_FOG if n > 0.3 else np.array([0.72, 0.44, 0.44] if fr.get('dusk') else [0.55, 0.6, 0.65]), 0.004 * (1 if fr['dead'] or n > 0.3 else 0) + 0.035 * m

    def grade(self):
        fr, cv = self.fr, self.cv
        c, z = cv.color, cv.depth
        fog, colour, rate = self.fog()
        far = 1 - np.exp(-np.clip(z, 0, 160) * rate)
        far = np.where(z > 1e8, 0.12 * fog,          # (the game's sky and its moon are drawn without fog: filmed 2026-12-24)
                       far * ((z < 100) | ('year' not in fr)))[..., None]
        c = c * (1 - far) + colour * far
        if 'year' in fr:
            c = c * self.year()
        if fr['bokeh'] > 0.02:
            coc = np.clip(fr['bokeh'] * np.abs(1 - fr['focus'] / np.clip(z, 0.05, 300)) * self.H / 60, 0, self.H / 60)
            for s in (1.0, 2.5, 5.0):
                s *= self.H / 540
                b = cv2.GaussianBlur(c.astype(np.float32), (0, 0), s)
                k = np.clip((cv2.GaussianBlur(coc.astype(np.float32), (0, 0), 1.5) - s * 0.5) / (s * 0.6), 0, 1)[..., None]
                c = c * (1 - k) + b * k
        if fr['blur'] > 0.05:
            c = cv2.GaussianBlur(c.astype(np.float32), (0, 0), fr['blur'] * self.H / 400)
        rgb = lambda v: np.array([(v >> 16) & 255, (v >> 8) & 255, v & 255]) / 255
        if fr['tint'] > 0:
            c = c * (1 - fr['tint']) + rgb(fr['tintColor']) * fr['tint']
        if fr['vignette'] > 0:
            ys, xs = np.mgrid[-1:1:self.H * 1j, -1:1:self.W * 1j]
            k = (np.clip((xs ** 2 + ys ** 2) / 1.6, 0, 1) ** 1.2 * fr['vignette'])[..., None]
            c = c * (1 - k) + rgb(fr['vignetteColor']) * k
        if fr.get('lens'):
            q = cv2.resize(self.k.lens, (self.W, self.H), interpolation=cv2.INTER_NEAREST)
            k = q[..., 3:] * fr['lens']
            c = c * (1 - k) + q[..., :3] * k
        c = c * (1 - fr['dim'])
        return c * (1 - fr['flash']) + fr['flash']

    def said(self, img):
        fr = self.fr
        if 'line' not in fr:
            return
        him = fr['who'] == 'him'
        text = LANG.get('speech.papon.%s.%s' % ('boss2' if him or fr['who'] == 'little' else 'band', fr['line']), fr['line'])
        text = page(fr.get('caption', text), fr.get('said', 0))
        if not text:
            return
        who = 'Papon: ' if him else 'Paponcito: ' if fr['who'] == 'little' else 'Cantante: ' if fr['who'] == 'singer' else 'Mariachi: '
        d = ImageDraw.Draw(img)
        W, H = img.size
        f = self.k.font.setdefault(H, ImageFont.truetype('/System/Library/Fonts/Helvetica.ttc', max(9, H // 26)))
        rows, room = [''], W * 0.9 - d.textlength(who, f)
        for w in text.split():
            if d.textlength(rows[-1] + ' ' + w, f) > room:
                rows.append(w)
            else:
                rows[-1] = (rows[-1] + ' ' + w).strip()
        y = H * (1 - BAR / 2) - H / 48 * len(rows)
        for i, row in enumerate(rows):
            w0 = d.textlength(who, f) if i == 0 else 0
            x = (W - w0 - d.textlength(row, f)) / 2
            if i == 0:
                d.text((x, y), who, (255, 190, 60), f)
            d.text((x + w0, y + i * H / 24), row, (255, 255, 255), f)

    def blocked(self, size, seen, over, junk):
        """What spoils the shot, by the drawn picture: something right on the lens, or whoever it is about hidden behind somebody."""
        fr, out, junk = self.fr, [], junk / size
        if junk > 0.3:
            out.append('%d%% of it is something right on the lens' % (junk * 100))
        if 'him' in fr['show'] and not fr['pov']:
            if seen < 0.002 * size:
                out.append('he is not in it')
            elif over > 0.45 * seen:
                out.append('%d%% of him is behind somebody' % (over * 100 / seen))
        return out

    def draw(self, geo):
        if self.fr.get('black'):
            # a black room, and him in it (client/GuardianFx.room)
            self.himself()
            self.wrong = []
            self.memories()
            self.lights()
            return self.cv.finish(self, True)[0]
        self.sky()
        self.portals()
        self.stage()
        self.cv.mark('before')
        self.himself()
        self.cv.mark('him')
        # over him: only what moves (the set's own walls are the simulator's business)
        self.actors()
        self.fans()
        self.cv.mark('over')
        self.serpents(geo)
        self.paper(geo)
        self.ignis()
        self.memories()
        self.lights()
        img, n = self.cv.finish(self)
        self.wrong = self.blocked(*n)
        return img


# ---------------------------------------------------------------- running it


STOCK, SCENES, GPU = None, {}, False


def shoot(job):
    name, i, size = job
    scene, poses, geo = SCENES[name]
    fr = scene['frames'][i]
    p = Picture(STOCK, scene, fr, poses, size[0] * AA, size[1] * AA)
    img = Image.fromarray(p.draw(geo))
    p.said(img)
    return name, i, np.asarray(img), p.wrong


def sheets(name, shots, size, kind='sheet'):
    """Contact sheets as tools/retake.py makes them: a take is a run of up to three pictures, two takes a row."""
    frames = SCENES[name][0]['frames']
    takes = []
    for i, fr in enumerate(frames):
        k = (fr['key'], fr['take'], fr['time'] - fr['i'] * 0)
        if fr['i'] == 0 or not takes:
            takes.append([])
        takes[-1].append(i)
    w, h, top, per = size[0], size[1], 16, 16
    f = ImageFont.truetype('/System/Library/Fonts/Helvetica.ttc', 13)
    out = []
    for s in range(0, len(takes), per):
        part = takes[s:s + per]
        rows = (len(part) + 1) // 2
        im = Image.new('RGB', (w * 6 + 8, rows * (h + top)), 'white')
        d = ImageDraw.Draw(im)
        for j, t in enumerate(part):
            x, y = (j % 2) * (w * 3 + 8), j // 2 * (h + top)
            fr = frames[t[0]]
            d.text((x + 3, y + 1), '%03d %s %s  [%s, %d-%d]' % (s + j + 1, fr['key'], fr['take'], fr['size'].lower(), fr['from'], fr['to']), 'black', f)
            for c, i in enumerate(t):
                im.paste(Image.fromarray(shots[name, i]), (x + c * w, y + top))
        p = os.path.join(OUT, '%s_%s_%d.jpg' % (name, kind, s // per + 1))
        im.save(p, quality=88)
        out.append(p)
    n = len(out) + 1
    while os.path.exists(os.path.join(OUT, '%s_%s_%d.jpg' % (name, kind, n))):
        os.remove(os.path.join(OUT, '%s_%s_%d.jpg' % (name, kind, n)))
        n += 1
    return out


def around(fr, on, tall, fov, tilt):
    """The same moment from every side of somebody's face: view(tall, angle, tilt).fov(fov) as FightTakes writes it, angle by angle."""
    who = fr['him'] if on == 'him' else fr['dancers'][int(on[6:] or 0)] if on.startswith('dancer') else next(b for b in fr['band'] if b[5] == int(on))
    x, y, z, yaw, h, _ = who
    at = fr['face'] if on == 'him' else [x, y + h * 0.76, z]
    f, d = (-math.sin(math.radians(yaw)), math.cos(math.radians(yaw))), tall * h / 2 / math.tan(math.radians(fov / 2))
    for a in range(-82, 90, 15):
        c, s, e = math.cos(math.radians(a)), math.sin(math.radians(a)), math.radians(tilt)
        eye = [at[0] + d * math.cos(e) * (f[0] * c - f[1] * s), at[1] - d * math.sin(e), at[2] + d * math.cos(e) * (f[1] * c + f[0] * s)]
        yield a, dict(fr, eye=eye, aim=at, fov=fov, roll=0, focus=d, flash=0, dim=0, blur=0, pov=False)


def main():
    global STOCK, GPU
    t0 = time.time()
    big = '--big' in sys.argv
    picks = [a for a in sys.argv[1:] if not a.startswith('--')] or [f[:-5] for f in sorted(os.listdir(DRAW)) if f.endswith('.json') and not f.endswith('_poses.json')]
    names = list(dict.fromkeys(a.split(':')[0] for a in picks))
    for n in names:
        geo = os.path.join(DRAW, n + '_geo.bin')
        SCENES[n] = json.load(open(os.path.join(DRAW, n + '.json'))), F.Poses(DRAW, n), np.memmap(geo, np.uint8, 'r') if os.path.getsize(geo) else b''
    opts = dict(a[2:].split('=', 1) for a in sys.argv[1:] if a.startswith('--') and '=' in a)
    if 'around' in opts:
        n = names[0]
        S = SCENES[n][0]
        fr = S['frames'][len(S['frames']) // 2]
        ring = list(around(fr, opts['around'], float(opts.get('tall', 1.6)), float(opts.get('fov', 60)), float(opts.get('tilt', 3))))
        S['frames'] = [f for _, f in ring]
    STOCK = Stock(names)
    GPU = '--cpu' not in sys.argv and fight_gpu.there()
    if GPU:
        fight_gpu.stock(STOCK)
    size = (960, 540) if big else CELL
    jobs = [(n, i, size) for n in names for i in range(len(SCENES[n][0]['frames']))]
    t1 = time.time()
    if len(jobs) > 3:
        with mp.get_context('fork').Pool(6) as pool:
            got = list(pool.imap_unordered(shoot, jobs, 4))
    else:
        got = list(map(shoot, jobs))
    shots = {(n, i): im for n, i, im, _ in got}
    for n, i, _, wrong in sorted(got, key=lambda g: (names.index(g[0]), g[1])):
        fr = SCENES[n][0]['frames'][i]
        for w in wrong:
            print('  ! %s %s.%s@%d: %s' % (n, fr['key'], fr['take'], fr['tick'], w))
    if 'around' in opts:
        page = Image.new('RGB', (4 * size[0], 3 * (size[1] + 16)), (255, 255, 255))
        for i, (a, f) in enumerate(ring):
            x, y = i % 4 * size[0], i // 4 * (size[1] + 16)
            page.paste(Image.fromarray(shots[n, i]), (x, y + 16))
            ImageDraw.Draw(page).text((x + 4, y + 2), '%s.%s@%d  angle %d' % (f['key'], f['take'], f['tick'], a), (0, 0, 0))
        p = os.path.join(OUT, n + '_around.jpg')
        page.save(p, quality=88)
        print(p)
        return
    for a in picks:
        n = a.split(':')[0]
        fs = SCENES[n][0]['frames']
        if '@' in a and len(fs) > 3:
            p = os.path.join(OUT, n + '_clip.mp4')
            v = cv2.VideoWriter(p, cv2.VideoWriter_fourcc(*'avc1'), 20, size)
            for i in range(len(fs)):
                v.write(shots[n, i][..., ::-1])
            v.release()
            import fight_sound
            print(fight_sound.onto(p, n, fs[0]['time'], fs[-1]['time']))
        elif big or '@' in a:
            for i, fr in enumerate(fs):
                p = os.path.join(OUT, '%s_%s_%s_%d.png' % (n, fr['key'], fr['take'], fr['tick']))
                Image.fromarray(shots[n, i]).save(p)
                print(p)
        else:
            for p in sheets(n, shots, size, 'pick' if ':' in a else 'sheet'):
                print(p)
    print('%d pictures: loaded in %.1f s, drawn in %.1f s' % (len(jobs), t1 - t0, time.time() - t1))


if __name__ == '__main__':
    main()
