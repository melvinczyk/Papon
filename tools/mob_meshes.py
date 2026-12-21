"""The pack's real mobs for the finale's animatic (2026-12-21, the user: "you need to include the actual mobs and mods they are from").

client/dev/MobCapture records what the game draws for every mob in tools/finale_mobs.txt (./gradlew packLibs runClient
-Pmobcapture=tools/finale_mobs.txt -> run/mobcapture/<ns>__<id>/): posed quads, texture uvs, colours, per render type, over an idle and a
walk loop (FRAMES frames, STEP ticks apart). This loads them for finale_raster: Mob.quads(clip, ticks) gives (P, UV, tid, rgb, mode) in the
entity's own frame (feet at 0, facing yaw 0 = +Z, as the game draws it), placed by Mob.world(at, yaw, k).

    python3.11 tools/mob_meshes.py sheet out.png        every captured mob in a grid, named (check them by eye)
"""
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
GLOW = ('eyes', 'energy_swirl', 'entity_translucent_emissive', 'beacon_beam', 'lightning', 'glow')
SEE = ('entity_translucent', 'item_entity_translucent', 'translucent')


def dirname(mob_id):
    return os.path.join(ROOT, mob_id.replace(':', '__'))


def available(mob_id):
    return os.path.exists(os.path.join(dirname(mob_id), 'mesh.json'))


class Mob:
    def __init__(self, mob_id, atlas):
        d = dirname(mob_id)
        m = json.load(open(os.path.join(d, 'mesh.json')))
        self.id, self.height, self.width, self.step = mob_id, m['height'], m['width'], m['step']
        raw = np.fromfile(os.path.join(d, 'frames.bin'), '<f4').reshape(-1, 9)
        tids = {}
        for name in m['textures']:
            img = np.asarray(Image.open(os.path.join(d, name)).convert('RGBA'), np.float32) / 255
            if img.shape[0] > img.shape[1] * 1.5 and img.shape[0] % img.shape[1] == 0:
                img = img[:img.shape[1]]          # an animated strip: its first frame
            tids[name] = (atlas.add(mob_id + '/' + name, img), img.shape[1], img.shape[0])
        self.clips, at = {}, 0
        for clip, frames in m['clips'].items():
            out = []
            for layers in frames:
                P, UV, T, C, M = [], [], [], [], []
                for L in layers:
                    v = raw[at:at + L['verts']]
                    at += L['verts']
                    if L['texture'] not in tids or len(v) < 4 or len(v) % 4:
                        continue
                    tid, w, h = tids[L['texture']]
                    q = v[:len(v) // 4 * 4].reshape(-1, 4, 9)
                    kind = L['type']
                    mode = R.ADD if any(g in kind for g in GLOW) else R.BLENDZ if any(s in kind for s in SEE) else R.OPAQUE
                    P.append(q[:, :, :3])
                    UV.append(q[:, :, 3:5] * [w, h])
                    T.append(np.full(len(q), tid))
                    C.append(q[:, :, 5:8])
                    M.append(np.full(len(q), mode))
                out.append(tuple(np.concatenate(a) if a else np.zeros((0, 4, 3)) for a in (P, UV, T, C, M)))
            self.clips[clip] = out

    def quads(self, clip, ticks):
        """The frame nearest `ticks` into a loop of `clip` ('idle' or 'walk')."""
        frames = self.clips.get(clip) or self.clips['idle']
        return frames[int(round(ticks / self.step)) % len(frames)]

    @staticmethod
    def world(P, at, yaw, k=1.0):
        """Entity frame -> world: the game's own turn (Axis.YP by 180 - yaw; captured at yaw 0)."""
        a = math.radians(-yaw)
        c, s = math.cos(a), math.sin(a)
        Rm = np.array([[c, 0, s], [0, 1, 0], [-s, 0, c]]) * k
        return P @ Rm.T + np.asarray(at, float)


def shade(P):
    """Flat light by each quad's normal (the game's two entity lights, roughly)."""
    n = np.cross(P[:, 1] - P[:, 0], P[:, 2] - P[:, 0])
    n /= np.linalg.norm(n, axis=1, keepdims=True) + 1e-9
    light = 0.55 + 0.45 * np.clip(np.abs(n @ np.array([0.2, 1.0, -0.7]) / 1.24), 0, 1)
    return light


def sheet(out, cols=10, cell=220):
    ids = [l.strip() for l in open(os.path.join(os.path.dirname(__file__), 'finale_mobs.txt')) if l.strip() and not l.startswith('#')]
    ids = [i for i in ids if available(i)]
    atlas = R.Atlas()
    mobs = [Mob(i, atlas) for i in ids]
    atlas.bake()
    rows = (len(mobs) + cols - 1) // cols
    img = Image.new('RGB', (cols * cell, rows * (cell + 18)), (40, 42, 48))
    from PIL import ImageDraw
    dr = ImageDraw.Draw(img)
    for n, mob in enumerate(mobs):
        P, UV, T, C, M = mob.quads('idle', 0)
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
        dr.text((x + 3, y + cell + 2), mob.id.split(':')[1][:30], fill=(230, 230, 230))
    img.save(out)
    print('%d mobs -> %s' % (len(mobs), out))


if __name__ == '__main__':
    if sys.argv[1] == 'sheet':
        sheet(sys.argv[2])
