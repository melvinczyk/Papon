"""The pack's real mobs for the finale's animatic (2026-12-21, the user: "you need to include the actual mobs and mods they are from").

client/dev/MobCapture records what the game draws for every mob in tools/finale_mobs.txt (./gradlew packLibs runClient
-Pmobcapture=tools/finale_mobs.txt -> run/mobcapture/<ns>__<id>/): posed quads, texture uvs, colours, per render type, over an idle and a
walk loop (FRAMES frames, STEP ticks apart). This loads them for finale_raster: Mob.quads(clip, ticks) gives (P, UV, tid, rgb, mode) in the
entity's own frame (feet at 0, facing yaw 0 = +Z, as the game draws it), placed by Mob.world(at, yaw, k).

    python3.11 tools/mob_meshes.py sheet out.png        every captured mob in a grid, named (check them by eye)
    python3.11 tools/mob_meshes.py acts out.png         every named act of theirs (client/MobActs), at its middle
    python3.11 tools/mob_meshes.py look out.png id[:clip[:n]] ...   strips: n frames of a clip in a row, from the front, one mob a row, all at one scale
    python3.11 tools/mob_meshes.py sizes                every captured mob's drawn size -> finale/MobSizes.java (the simulator's bodies)
"""
import hashlib
import json
import math
import os
import sys

import numpy as np
from PIL import Image

sys.path.insert(0, os.path.dirname(__file__))
import finale_raster as R  # noqa: E402

ROOT = os.path.join(os.path.dirname(__file__), '..', 'run', 'mobcapture')
# render types that glow (drawn additive, unlit) and the ones drawn see-through
GLOW = ('eyes', 'eye_', 'blinding', 'flickering', 'glowing', 'energy_swirl', 'entity_translucent_emissive', 'beacon_beam', 'lightning', 'glow')
SEE = ('entity_translucent', 'item_entity_translucent', 'translucent')


def visible(q, img):
    """Which quads draw anything: not faded out (vertex alpha), not degenerate, and some texel of their region not clear (models keep
    hidden parts as quads on empty texture: Azazel's, the Ur-Ghast's spread blocks wide round them)."""
    keep = q[:, :, 8].max(1) > 0.02
    area = np.linalg.norm(np.cross(q[:, 1, :3] - q[:, 0, :3], q[:, 2, :3] - q[:, 0, :3]), axis=1)
    keep &= area > 1e-7
    h, w = img.shape[:2]
    uv = q[:, :, 3:5]
    lo, hi = uv.min(1), uv.max(1)
    any_ink = np.zeros(len(q), bool)
    for fx in (0.1, 0.3, 0.5, 0.7, 0.9):                 # a 5 x 5 sample of each quad's texture region
        for fy in (0.1, 0.3, 0.5, 0.7, 0.9):
            u = lo + (hi - lo) * [fx, fy]
            x = np.clip((u[:, 0] * w).astype(int), 0, w - 1)
            y = np.clip((u[:, 1] * h).astype(int), 0, h - 1)
            any_ink |= img[y, x, 3] > 0.1
    return keep & any_ink


def dirname(mob_id):
    return os.path.join(ROOT, mob_id.replace(':', '__'))


def available(mob_id):
    return os.path.exists(os.path.join(dirname(mob_id), 'mesh.json'))


STANDING = ('block_factorys_bosses:underworld_knight',)


CACHE = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'build', 'finale', 'cache', 'mobs')
FIELDS = ('P', 'UV', 'T', 'C', 'M')


class Mob:
    """A captured mob. Working out what its frames show takes most of a tenth of a second a mob: done once a capture and kept (CACHE), one file a field,
    mapped into memory, so loading a hundred of them is nothing and every worker shares them."""

    def __init__(self, mob_id, atlas):
        d = dirname(mob_id)
        m = json.load(open(os.path.join(d, 'mesh.json')))
        self.id, self.height, self.width, self.step = mob_id, m['height'], m['width'], m['step']
        self.hold = set(m.get('hold', []))        # played once, then held on its last frame (client/MobActs.once)
        tids, imgs = [], {}
        for name in m['textures']:
            img = np.asarray(Image.open(os.path.join(d, name)).convert('RGBA'), np.float32) / 255
            if img.shape[0] > img.shape[1] * 1.5 and img.shape[0] % img.shape[1] == 0:
                img = img[:img.shape[1]]          # an animated strip: its first frame
            tids.append(atlas.add(mob_id + '/' + name, img))
            imgs[name] = img
        self.tids = np.array(tids, np.int64)
        stamp = '%d-%d-%d' % tuple(os.stat(p).st_mtime_ns for p in (os.path.join(d, 'mesh.json'), os.path.join(d, 'frames.bin'), os.path.abspath(__file__)))
        base = os.path.join(CACHE, mob_id.replace(':', '__'))
        try:
            self.meta = json.load(open(base + '.json'))
            fresh = self.meta['stamp'] == stamp
        except (OSError, ValueError, KeyError):
            fresh = False
        if not fresh:
            self.work_out(d, m, imgs, base, stamp)
        self.data = [np.load('%s.%s.npy' % (base, f), mmap_mode='r').view(np.ndarray) for f in FIELDS]
        self.reach, spans = self.meta['reach'], iter(self.meta['spans'])
        self.clips = {c: [Span(self, *next(spans)) for _ in fs] for c, fs in m['clips'].items()}

    def work_out(self, d, m, imgs, base, stamp):
        raw = np.fromfile(os.path.join(d, 'frames.bin'), '<f4').reshape(-1, 9)
        names, out, spans, at, n = list(m['textures']), [[] for _ in FIELDS], [], 0, 0
        for clip, frames in m['clips'].items():
            for layers in frames:
                first = n
                for L in layers:
                    v = raw[at:at + L['verts']]
                    at += L['verts']
                    if L['texture'] not in imgs or L['texture'].endswith('misc_shadow.png') or len(v) < 4 or len(v) % 4:
                        continue
                    h, w = imgs[L['texture']].shape[:2]
                    q = v[:len(v) // 4 * 4].reshape(-1, 4, 9)
                    q = q[visible(q, imgs[L['texture']])]
                    kind = L['type']
                    mode = R.ADD if any(g in kind for g in GLOW) else R.BLENDZ if any(s in kind for s in SEE) else R.OPAQUE
                    for o, a in zip(out, (q[:, :, :3], q[:, :, 3:5] * [w, h], np.full(len(q), names.index(L['texture'])), q[:, :, 5:8], np.full(len(q), mode))):
                        o.append(a)
                    n += len(q)
                spans.append((first, n))
        empty = ((0, 4, 3), (0, 4, 2), (0,), (0, 4, 3), (0,))
        data = [np.concatenate(o) if o else np.zeros(e) for o, e in zip(out, empty)]
        if n and np.abs(data[0]).max() > 500:    # recorded where it lay in the world, not round itself (the body pillow, which places itself: nobody ever saw it here, 6000 blocks off)
            lo, hi = data[0].reshape(-1, 3).min(0), data[0].reshape(-1, 3).max(0)
            data[0] = data[0] - [(lo[0] + hi[0]) / 2, lo[1], (lo[2] + hi[2]) / 2]
        for a, b in spans:                       # in the order they are drawn: its solid faces, then the see-through ones, then what glows
            o = a + np.argsort(data[4][a:b], kind='stable')
            for f in data:
                f[a:b] = f[o]
        os.makedirs(CACHE, exist_ok=True)
        for f, a in zip(FIELDS, data):
            tmp = '%s.%s.%d.npy' % (base, f, os.getpid())
            np.save(tmp, a.astype(np.int64) if f in 'TM' else a)
            os.replace(tmp, '%s.%s.npy' % (base, f))
        sig = hashlib.sha1(raw.tobytes() + json.dumps(m, sort_keys=True).encode())       # what it is, whenever it was recorded
        for name in names:
            sig.update(imgs[name].tobytes())
        self.meta = {'stamp': stamp, 'sig': sig.hexdigest(), 'spans': spans, 'reach': float(np.sqrt((data[0].reshape(-1, 3) ** 2).sum(1).max())) if n else 0.0}
        json.dump(self.meta, open(base + '.json', 'w'))

    def quads(self, clip, ticks):
        """How it is `ticks` into `clip` ('idle', 'walk', or one of client/MobActs' own: a loop, or held at its end). An idle's captured stretch is rarely its whole loop: played
        there and back, it never snaps (2026-12-21: Helvar dropped into a lunge and back up every two seconds), without the first frames,
        still on their way from the rest pose; the STANDING ones' idle is a fighting crouch or a heap of bones: their rest pose."""
        frames = self.clips.get(clip) or self.clips['idle']
        n, u = len(frames), max(0.0, ticks / self.step)
        if self.id in STANDING and clip in ('idle', 'walk') or n < 2:
            return frames[0]
        if clip in self.hold:
            pick = lambda k: min(max(0, k), n - 1)
        elif clip == 'idle' and n > 6:
            m = n - 4
            pick = lambda k: 3 + (k % (2 * m) if k % (2 * m) <= m else 2 * m - k % (2 * m))
        else:
            pick = lambda k: k % n
        k = int(math.floor(u + 1e-6))
        if u - k < 1e-3:
            return frames[pick(k)]
        return Between([frames[pick(k + d)] for d in (-1, 0, 1, 2)], u - k)

    @staticmethod
    def world(P, at, yaw, k=1.0):
        """Entity frame -> world: the game's own turn (Axis.YP by 180 - yaw; captured at yaw 0)."""
        a = math.radians(-yaw)
        c, s = math.cos(a), math.sin(a)
        Rm = np.array([[c, 0, s], [0, 1, 0], [-s, 0, c]]) * k
        return P @ Rm.T + np.asarray(at, float)


class Span:
    """One frame of a mob: (P, UV, tid, rgb, mode), out of the mapped arrays when asked for."""

    def __init__(self, mob, a, b):
        self.mob, self.a, self.b, self._box = mob, a, b, None

    def __getitem__(self, k):
        v = self.mob.data[k][self.a:self.b]
        return self.mob.tids[v] if k == 2 else np.asarray(v)

    def at(self, field):
        """One of FIELDS as it is kept (T: which of the mob's own textures), mapped, not copied."""
        return self.mob.data[FIELDS.index(field)][self.a:self.b]

    def box(self):
        """The box round it, (lo, hi) in the mob's frame."""
        if self._box is None:
            self._box = R.box_of(self.at('P'))
        return self._box

    def __len__(self):
        return 5

    def __iter__(self):
        return (self[k] for k in range(5))


class Between:
    """A mob between two of its recorded frames (2026-12-22, the user: "like they move in 5 fps"): the recording has ten a second, and the nearest was shown. Every vertex goes
    through the four frames round the moment on a curve (Catmull-Rom); where a frame has other quads than its neighbour (a flame, a part that comes and goes) the nearer one is it."""

    def __init__(self, four, f):
        self.four, self.f, self.near = four, f, four[1 if f < 0.5 else 2]

    def at(self, field):
        return self.near.at(field)

    def box(self):
        a, b = self.four[1].box(), self.four[2].box()
        return np.concatenate([np.minimum(a[:3], b[:3]), np.maximum(a[3:], b[3:])])

    def __len__(self):
        return 5

    def __iter__(self):
        four, f, near = self.four, self.f, self.near
        P, UV, tid, C, mode = near
        P, C = np.array(P), np.array(C)
        runs = [{r[0]: r for r in alike(near, g)} for g in four]
        for kind, a, b, _, _ in alike(near, near):
            q = [four[i][0][runs[i][kind][3]:runs[i][kind][4]] if kind in runs[i] else None for i in range(4)]
            if q[1] is None or q[2] is None:
                continue
            A, B, Cc, D = q[1] if q[0] is None else q[0], q[1], q[2], q[2] if q[3] is None else q[3]
            P[a:b] = B + 0.5 * f * ((Cc - A) + f * ((2 * A - 5 * B + 4 * Cc - D) + f * (3 * (B - Cc) + D - A)))
            u, v = four[1][3][runs[1][kind][3]:runs[1][kind][4]], four[2][3][runs[2][kind][3]:runs[2][kind][4]]
            C[a:b] = u + (v - u) * f
        return iter((P, UV, tid, C, mode))


def kinds(s):
    """A frame's quads by what they are: {(kind, texture): (from, to)}, each a run (they are kept in the order they are drawn)."""
    seen = s.mob.__dict__.setdefault('runs', {})
    if s.a not in seen:
        k = s.at('M') * 1000 + s.at('T')
        cut = [0, *(np.flatnonzero(np.diff(k)) + 1).tolist(), len(k)] if len(k) else [0]
        out, n = {}, {}
        for a, b in zip(cut, cut[1:]):
            n[k[a]] = n.get(k[a], 0) + 1
            out[(int(k[a]), n[k[a]])] = (a, b)
        seen[s.a] = out
    return seen[s.a]


class Into:
    """A mob on its way from one act into the next (client/LineCast's BLEND): every vertex between the two, by `k`; what only the next has is simply there."""

    def __init__(self, old, new, k):
        self.old, self.new, self.k = old, new, k * k * (3 - 2 * k)

    def at(self, field):
        return self.new.at(field)

    def box(self):
        a, b = self.old.box(), self.new.box()
        return np.concatenate([np.minimum(a[:3], b[:3]), np.maximum(a[3:], b[3:])])

    def __len__(self):
        return 5

    def __iter__(self):
        P, UV, tid, C, mode = self.new
        P, Q = np.array(P), self.old[0] if isinstance(self.old, Span) else next(iter(self.old))
        x, y = kinds(getattr(self.new, 'near', self.new)), kinds(getattr(self.old, 'near', self.old))
        for n, (a, b) in x.items():
            if n in y and y[n][1] - y[n][0] == b - a:
                P[a:b] += (1 - self.k) * (Q[y[n][0]:y[n][1]] - P[a:b])
        return iter((P, UV, tid, C, mode))


def alike(a, b):
    """What is the same in two frames: (kind, from, to, from there, to there) of every run of quads that is as long in both, gone no further than a limb does in a tenth of a second
    (by how big it is drawn, not only by its hitbox: the sandworm is 14 blocks of worm on one of 2.5, and every quick move of it fell back to the nearest frame, ten a second)."""
    seen, k = a.mob.__dict__.setdefault('alike', {}), (a.a, b.a)
    if k not in seen:
        x, y, far = kinds(a), kinds(b), max(1.5, 0.6 * a.mob.height, 0.5 * a.mob.reach)
        seen[k] = [(n, *r, *y[n]) for n, r in x.items() if n in y and r[1] - r[0] == y[n][1] - y[n][0]
                   and (a is b or np.abs(a.at('P')[r[0]:r[1]] - b.at('P')[y[n][0]:y[n][1]]).max() < far)]
    return seen[k]


def shade(P):
    """Flat light by each quad's normal (the game's two entity lights, roughly)."""
    n = np.cross(P[:, 1] - P[:, 0], P[:, 2] - P[:, 0])
    n /= np.linalg.norm(n, axis=1, keepdims=True) + 1e-9
    light = 0.55 + 0.45 * np.clip(np.abs(n @ np.array([0.2, 1.0, -0.7]) / 1.24), 0, 1)
    return light


def sheet(out, cols=10, cell=220, acts=False):
    """Every captured mob in a grid; `acts`: every named act of theirs instead, at its middle."""
    ids = [l.strip() for l in open(os.path.join(os.path.dirname(__file__), 'finale_mobs.txt')) if l.strip() and not l.startswith('#')]
    ids = [i for i in ids if available(i)]
    atlas = R.Atlas()
    mobs = [(Mob(i, atlas), 'idle') for i in ids]
    if acts:
        mobs = [(m, c) for m, _ in mobs for c in m.clips if c not in ('idle', 'walk')]
    atlas.bake()
    rows = (len(mobs) + cols - 1) // cols
    img = Image.new('RGB', (cols * cell, rows * (cell + 18)), (40, 42, 48))
    from PIL import ImageDraw
    dr = ImageDraw.Draw(img)
    for n, (mob, clip) in enumerate(mobs):
        P, UV, T, C, M = mob.clips[clip][len(mob.clips[clip]) // 2] if acts else mob.quads('idle', 0)
        if not len(P):
            continue
        lo, hi = P.reshape(-1, 3).min(0), P.reshape(-1, 3).max(0)
        mid = (lo + hi) / 2
        size = max(hi - lo) + 0.3
        fov = 40
        dist = size / 2 / math.tan(math.radians(fov / 2)) * 1.15
        d = np.array([0.55, 0.25, 0.8])
        d /= np.linalg.norm(d)
        eye = mid + d * dist
        f = mid - eye
        f /= np.linalg.norm(f)
        r = np.cross(f, [0, 1, 0])
        r /= np.linalg.norm(r)
        u = np.cross(r, f)
        color = np.full((cell, cell, 3), 0.24, np.float32)
        depth = np.full((cell, cell), 1e9, np.float32)
        rgb = C * shade(P)[:, None, None]
        alpha = np.ones((len(P), 4))
        R.quads(np.ascontiguousarray(P, float), np.ascontiguousarray(UV, float), T.astype(np.int64), np.ascontiguousarray(rgb, float),
                M.astype(np.int64), alpha, atlas.data, atlas.table, eye, r, u, f, (cell / 2) / math.tan(math.radians(fov / 2)), color, depth)
        x, y = n % cols * cell, n // cols * (cell + 18)
        img.paste(Image.fromarray((np.clip(color, 0, 1) * 255).astype(np.uint8)), (x, y))
        dr.text((x + 3, y + cell + 2), (mob.id.split(':')[1] + ('' if clip == 'idle' else ' ' + clip))[:34], fill=(230, 230, 230))
    img.save(out)
    print('%d mobs -> %s' % (len(mobs), out))


def look(out, wants, cell=200, yaw=25, across=1):
    """One row a clip: its frames in a row (first to last), seen from ahead and a little to the side, the camera still: what moves is seen to move."""
    from PIL import ImageDraw
    atlas, rows, mobs = R.Atlas(), [], {}
    for w in wants:
        ns, i, *rest = w.split(':')
        i, clip, n = ns + ':' + i, rest[0] if rest else 'idle', int(rest[1]) if len(rest) > 1 else 6
        if not available(i):
            print('no recording of', i)
            continue
        m = mobs.get(i) or mobs.setdefault(i, Mob(i, atlas))
        if clip in m.clips:
            rows.append((m, clip, n))
        else:
            print(i, 'has no', clip)
    atlas.bake()
    wide = max(n for _, _, n in rows)
    img = Image.new('RGB', (cell * wide * across, -(-len(rows) // across) * cell), (40, 42, 48))
    dr = ImageDraw.Draw(img)
    for i, (m, clip, n) in enumerate(rows):
        x0, y = i % across * wide, i // across
        fs = m.clips[clip]
        P = np.concatenate([f[0].reshape(-1, 3) for f in fs if len(f[0])])
        lo, hi = np.percentile(P, 0.5, 0), np.percentile(P, 99.5, 0)
        mid, size = (lo + hi) / 2, max(hi - lo) + 0.2
        dist = size / 2 / math.tan(math.radians(20)) * 1.1
        d = np.array([math.sin(math.radians(yaw)) * 0.97, 0.12, math.cos(math.radians(yaw)) * 0.97])
        d /= np.linalg.norm(d)
        eye, f = mid + d * dist, -d
        r = np.cross(f, [0, 1, 0])
        r /= np.linalg.norm(r)
        u = np.cross(r, f)
        for x in range(n):
            P, UV, T, C, M = fs[round(x * (len(fs) - 1) / max(1, n - 1))]
            color, depth = np.full((cell, cell, 3), 0.24, np.float32), np.full((cell, cell), 1e9, np.float32)
            gx = np.linspace(lo[0] - 1, hi[0] + 1, 2)
            floor = np.array([[[gx[0], 0, lo[2] - 1], [gx[1], 0, lo[2] - 1], [gx[1], 0, hi[2] + 1], [gx[0], 0, hi[2] + 1]]], float)
            if len(P):
                R.quads(np.ascontiguousarray(P, float), np.ascontiguousarray(UV, float), T.astype(np.int64), np.ascontiguousarray(C * shade(P)[:, None, None], float), M.astype(np.int64),
                        np.ones((len(P), 4)), atlas.data, atlas.table, eye, r, u, f, (cell / 2) / math.tan(math.radians(20)), color, depth)
            tile = Image.fromarray((np.clip(color, 0, 1) * 255).astype(np.uint8))
            # the floor's front edge under its feet, to see them slide or leave it
            td, k = ImageDraw.Draw(tile), (cell / 2) / math.tan(math.radians(20))
            pts = []
            for q in floor[0]:
                v = q - eye
                pts.append((cell / 2 + k * (v @ r) / (v @ f), cell / 2 - k * (v @ u) / (v @ f)))
            td.polygon(pts, outline=(95, 100, 112))
            img.paste(tile, ((x0 + x) * cell, y * cell))
        dr.text((x0 * cell + 4, y * cell + 3), '%s %s' % (m.id.split(':')[1], clip), fill=(255, 230, 120))
    img.save(out)
    print('%d rows -> %s' % (len(rows), out))


SIZES = os.path.join(os.path.dirname(__file__), '..', 'src', 'main', 'java', 'com', 'groid', 'papon', 'finale', 'MobSizes.java')


def wpct(v, w, q):
    o = np.argsort(v)
    c = np.cumsum(w[o])
    return v[o][min(len(v) - 1, np.searchsorted(c, q * c[-1]))]


def body(Q):
    """Its body's box, (lo, hi): across, the middle 80% of its drawn surface (by area: a sword, a shield, a tail or a wing held out is
    not its body), up from its feet to the top of all but the last 2% (a crest or a spike); feet at 0."""
    area = np.linalg.norm(np.cross(Q[:, 1] - Q[:, 0], Q[:, 2] - Q[:, 0]), axis=1) + 1e-9
    c = Q.mean(1)
    lo = np.array([wpct(c[:, 0], area, 0.1), 0.0, wpct(c[:, 2], area, 0.1)])
    hi = np.array([wpct(c[:, 0], area, 0.9), wpct(Q[:, :, 1].max(1), area, 0.98), wpct(c[:, 2], area, 0.9)])
    return lo, hi


def sizes():
    """Every captured mob's body as drawn (its idle loop's extent round its feet: half width, half depth, height, at scale 1), written as
    finale/MobSizes.java: Room and Rope size their bodies by it, so the simulator checks what the game shows, not the hitbox."""
    ids = [l.strip() for l in open(os.path.join(os.path.dirname(__file__), 'finale_mobs.txt')) if l.strip() and not l.startswith('#')]
    atlas = R.Atlas()
    rows = []
    for i in ids:
        if not available(i):
            continue
        m = Mob(i, atlas)
        Q = np.concatenate([f[0] for f in m.clips['idle'] if len(f[0])])          # quads, (n, 4, 3)
        lo, hi = body(Q)
        rows.append('            Map.entry("%s", new double[]{%.2f, %.2f, %.2f, %.2f, %.2f})' % (i, (hi[0] - lo[0]) / 2, (hi[2] - lo[2]) / 2, hi[1],
                                                                                    (hi[0] + lo[0]) / 2, (hi[2] + lo[2]) / 2))
    with open(SIZES, 'w') as f:
        f.write('package com.groid.papon.finale;\n\nimport java.util.Map;\n\n'
                '/** Generated by tools/mob_meshes.py sizes from the captures (client/dev/MobCapture): every finale mob\'s body as the game draws it\n'
                ' *  (its body: the middle 80% of its drawn surface across, not a held-out sword or tail; half width, half depth, height, and where that\n'
                ' *  box\'s middle is off its feet: x, z, facing yaw 0 (+z), in blocks at scale 1),\n'
                ' *  for the simulator. Never edit: recapture and regenerate. */\n'
                'public final class MobSizes {\n    private MobSizes() {}\n\n    public static final Map<String, double[]> DRAWN = Map.ofEntries(\n'
                + ',\n'.join(rows) + ');\n\n'
                '    /** Its drawn body, or the given one when it was never captured. */\n'
                '    public static double[] of(String id, double hx, double hz, double h) { return DRAWN.getOrDefault(id, new double[]{hx, hz, h, 0, 0}); }\n\n'
                '    /** Where its drawn body\'s middle is off its feet at a yaw and a scale, {x, z} (the game turns a model by 180 - yaw; captured at 0). */\n'
                '    public static double[] offset(String id, float yaw, double scale) {\n'
                '        double[] b = DRAWN.get(id);\n'
                '        if (b == null) return new double[]{0, 0};\n'
                '        double a = Math.toRadians(-yaw), c = Math.cos(a), s = Math.sin(a);\n'
                '        return new double[]{(c * b[3] + s * b[4]) * scale, (-s * b[3] + c * b[4]) * scale};\n'
                '    }\n}\n')
    print('%d sizes -> %s' % (len(rows), os.path.normpath(SIZES)))


if __name__ == '__main__':
    if sys.argv[1] == 'sheet':
        sheet(sys.argv[2])
    elif sys.argv[1] == 'acts':
        sheet(sys.argv[2], acts=True)
    elif sys.argv[1] == 'look':
        look(sys.argv[2], sys.argv[3:])
    elif sys.argv[1] == 'sizes':
        sizes()
