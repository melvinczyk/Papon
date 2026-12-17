#!/usr/bin/env python3.11
"""The finale's Act I as an animatic, without starting Minecraft: every frame of the scene's own timeline, drawn from the real
assets, with its sound.

  ./gradlew test --tests '*OfrendaSimTest*'          # writes build/finale/act1_timeline.json (the camera, every actor, per tick)
  tools/finale_sim.sh                                 # or this: the same in ~3 s, no Gradle
  python3.11 tools/finale_animatic.py [--draft] [--take a,b] [--fps 20] [--size 640x360] [--from T] [--to T] [--frame T] [--jobs N]
                                      [--no-audio] [--no-video]

Out: build/finale/act1_animatic.mp4 (with audio), build/finale/act1_sheet.png (one frame per take and per line), frames in
build/finale/animatic/. The timeline is what the game plays (OfrendaBlocking + OfrendaCamera evaluated by the simulator), so the
framing, blocking and timing here are the game's; the look is an approximation:
  - the truck from the simulator's block list (the template + the shutters), vanilla block textures from the game jar
    ($PAPON_MC_JAR or the CurseForge install), simple block shapes; the lot and the road per pixel; no long grass or marigolds;
  - the ghost (papon_ascended), the mourners (customer_papon, hats, sizes, held props) and the old van (caravan, see-through)
    posed from their GeckoLib animations the way GeckoLib does (rest + keyed rotation, X mirrored, Y(180 - yaw));
  - the altar props from meshes/finale_*.json;
  - night light: sky light at night plus the altar's candle light blocks (level 11), Minecraft's light curve at 50% brightness;
    no shadows; the moon and stars approximate.
"""
import argparse
import json
import math
import multiprocessing as mp
import os
import subprocess
import sys
import zipfile
from io import BytesIO

import numpy as np
from PIL import Image, ImageDraw, ImageFont

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import anim_preview as AP  # noqa: E402
import pose_solver as PS  # noqa: E402

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
ASSETS = os.path.join(ROOT, 'src/main/resources/assets/papon')
OUT = os.path.join(ROOT, 'build/finale')
TIMELINE = os.path.join(OUT, 'act1_timeline.json')
MC_JARS = [os.environ.get('PAPON_MC_JAR', ''),
           os.path.expanduser('~/Documents/curseforge/minecraft/Install/versions/1.20.1/1.20.1.jar'),
           os.path.expanduser('~/.gradle/caches/forge_gradle/minecraft_repo/versions/1.20.1/client-extra.jar')]
MC_ASSETS = os.path.expanduser('~/Documents/curseforge/minecraft/Install/assets')
NEAR = 0.05
# keep in step with client/FinaleActorRenderer (GR GG GB GA, TICKET_IN_HAND) and CaravanRenderer's ghost colour
GHOST_TINT, GHOST_ALPHA, TICKET_IN_HAND = (0.86, 0.94, 1.0), 0.9, 0.46
VAN_TINT, VAN_ALPHA = (0.72, 1.0, 0.86), 0.5

def dist2(a, b):
    return float(np.sum((np.asarray(a, float) - np.asarray(b, float)) ** 2))


def in_van(tl, t):
    return t >= tl['cues']['door'] + 4


# ---------------------------------------------------------------- textures


def _rgba(img):
    a = np.asarray(img.convert('RGBA'), np.float32) / 255
    if a.shape[0] > a.shape[1]:  # animated strip: its first frame
        a = a[:a.shape[1]]
    return a


class Tex:
    jar = None
    cache = {}

    @classmethod
    def block(cls, name):
        key = 'block/' + name
        if key not in cls.cache:
            if cls.jar is None:
                cls.jar = zipfile.ZipFile(next(j for j in MC_JARS if j and os.path.exists(j)))
            try:
                cls.cache[key] = _rgba(Image.open(BytesIO(cls.jar.read('assets/minecraft/textures/block/%s.png' % name))))
            except KeyError:
                cls.cache[key] = np.ones((16, 16, 4), np.float32) * [1, 0, 1, 1]
        return cls.cache[key]

    @classmethod
    def vanilla(cls, path):
        if path not in cls.cache:
            if cls.jar is None:
                cls.jar = zipfile.ZipFile(next(j for j in MC_JARS if j and os.path.exists(j)))
            cls.cache[path] = np.asarray(Image.open(BytesIO(cls.jar.read(path))).convert('RGBA'), np.float32) / 255
        return cls.cache[path]

    @classmethod
    def papon(cls, rel):
        if rel not in cls.cache:
            cls.cache[rel] = np.asarray(Image.open(os.path.join(ASSETS, rel)).convert('RGBA'), np.float32) / 255
        return cls.cache[rel]


GRASS_TINT = np.array([0x91, 0xBD, 0x59], np.float32) / 255

# ---------------------------------------------------------------- light


CANDLES = np.array([[3.5, 65.5, 8.5], [6.5, 65.5, 8.5], [4.5, 64.5, 10.5]], np.float32)  # FinaleSet.ofrenda's light blocks
CANDLE_LEVEL = 11
NIGHT_SKY = np.array([0.20, 0.23, 0.34], np.float32)
WARM = np.array([1.0, 0.80, 0.56], np.float32)


def curve(level):
    f = np.clip(level, 0, 15) / 15
    b = f / (4 - 3 * f)
    return 0.5 * b + 0.5 * (1 - (1 - b) ** 4)  # brightness 50%


def block_level(p):
    p = np.atleast_2d(p)
    d = np.abs(p[:, None, :] - CANDLES[None]).sum(-1)
    return np.clip(CANDLE_LEVEL - d.min(1), 0, 15)


def light_rgb(level):
    return np.clip(NIGHT_SKY + WARM * curve(level)[..., None], 0, 1)


def face_shade(n):
    n = n / (np.linalg.norm(n) + 1e-9)
    return 0.6 * n[0] ** 2 + 0.8 * n[2] ** 2 + (1.0 if n[1] > 0 else 0.5) * n[1] ** 2


# ---------------------------------------------------------------- matrices


def T(x, y, z):
    m = np.eye(4)
    m[:3, 3] = (x, y, z)
    return m


def S(s):
    m = np.eye(4)
    m[0, 0] = m[1, 1] = m[2, 2] = s
    return m


def Ry(deg):
    a = math.radians(deg)
    c, s = math.cos(a), math.sin(a)
    m = np.eye(4)
    m[0, 0], m[0, 2], m[2, 0], m[2, 2] = c, s, -s, c
    return m


def Rx(deg):
    a = math.radians(deg)
    c, s = math.cos(a), math.sin(a)
    m = np.eye(4)
    m[1, 1], m[1, 2], m[2, 1], m[2, 2] = c, -s, s, c
    return m


def Rz(deg):
    a = math.radians(deg)
    c, s = math.cos(a), math.sin(a)
    m = np.eye(4)
    m[0, 0], m[0, 1], m[1, 0], m[1, 1] = c, -s, s, c
    return m


MIR = np.diag([-1.0, 1, 1, 1])


def apply(m, p):
    return p @ m[:3, :3].T + m[:3, 3]


# ---------------------------------------------------------------- the camera and the frame buffer


class View:
    def __init__(self, W, H, eye, aim, fov, roll):
        self.W, self.H = W, H
        self.eye = np.array(eye, float)
        f = np.array(aim, float) - self.eye
        f /= np.linalg.norm(f)
        r = np.cross(f, [0, 1, 0])
        if np.linalg.norm(r) < 1e-6:
            r = np.array([1.0, 0, 0])
        r /= np.linalg.norm(r)
        u = np.cross(r, f)
        if roll:
            a = math.radians(roll)
            r, u = r * math.cos(a) + u * math.sin(a), -r * math.sin(a) + u * math.cos(a)
        self.f, self.r, self.u = f, r, u
        self.focal = (H / 2) / math.tan(math.radians(fov) / 2)
        self.color = np.zeros((H, W, 3), np.float32)
        self.depth = np.full((H, W), np.inf, np.float32)

    def cam(self, p):
        d = p - self.eye
        return np.stack([d @ self.r, d @ self.u, d @ self.f], -1)

    def rays(self):
        ys, xs = np.mgrid[0:self.H, 0:self.W].astype(np.float32)
        cx = (xs + 0.5 - self.W / 2) / self.focal
        cy = -(ys + 0.5 - self.H / 2) / self.focal
        d = self.f[None, None] + cx[..., None] * self.r[None, None] + cy[..., None] * self.u[None, None]
        return d  # unnormalised: forward component 1


def clip_near(pc, at):
    out_p, out_a = [], []
    n = len(pc)
    for i in range(n):
        a, b = pc[i], pc[(i + 1) % n]
        aa, ab = at[i], at[(i + 1) % n]
        ina, inb = a[2] > NEAR, b[2] > NEAR
        if ina:
            out_p.append(a)
            out_a.append(aa)
        if ina != inb:
            k = (NEAR - a[2]) / (b[2] - a[2])
            out_p.append(a + (b - a) * k)
            out_a.append(aa + (ab - aa) * k)
    return np.array(out_p), np.array(out_a)


def raster(view, P, UV, tex, rgb, mode, alpha=1.0, layer=None):
    """One polygon: world points P (n x 3), texture coords UV (n x 2, in texels), colour multiplier rgb.
    mode: 'opaque' (cutout, writes depth), 'blend' (alpha over, tests depth), 'add' (additive, tests depth).
    layer: (color, depth, alpha) of a see-through actor drawn opaque into its own buffer."""
    pc = view.cam(P)
    if (pc[:, 2] <= NEAR).all():
        return
    if (pc[:, 2] <= NEAR).any():
        pc, UV = clip_near(pc, UV)
        if len(pc) < 3:
            return
    W, H, f = view.W, view.H, view.focal
    sx = W / 2 + f * pc[:, 0] / pc[:, 2]
    sy = H / 2 - f * pc[:, 1] / pc[:, 2]
    if sx.max() < 0 or sx.min() >= W or sy.max() < 0 or sy.min() >= H:
        return
    iz = 1 / pc[:, 2]
    th, tw = tex.shape[:2]
    color, depth = (layer[0], layer[1]) if layer else (view.color, view.depth)
    for k in range(1, len(pc) - 1):
        tri = (0, k, k + 1)
        xs, ys = sx[list(tri)], sy[list(tri)]
        x0, x1 = int(max(0, math.floor(xs.min()))), int(min(W - 1, math.ceil(xs.max())))
        y0, y1 = int(max(0, math.floor(ys.min()))), int(min(H - 1, math.ceil(ys.max())))
        if x0 > x1 or y0 > y1:
            continue
        d = (ys[1] - ys[2]) * (xs[0] - xs[2]) + (xs[2] - xs[1]) * (ys[0] - ys[2])
        if abs(d) < 1e-9:
            continue
        gx, gy = np.meshgrid(np.arange(x0, x1 + 1, dtype=np.float32) + 0.5, np.arange(y0, y1 + 1, dtype=np.float32) + 0.5)
        l0 = ((ys[1] - ys[2]) * (gx - xs[2]) + (xs[2] - xs[1]) * (gy - ys[2])) / d
        l1 = ((ys[2] - ys[0]) * (gx - xs[2]) + (xs[0] - xs[2]) * (gy - ys[2])) / d
        l2 = 1 - l0 - l1
        m = (l0 >= -1e-5) & (l1 >= -1e-5) & (l2 >= -1e-5)
        if not m.any():
            continue
        w = l0 * iz[0] + l1 * iz[k] + l2 * iz[k + 1]
        z = 1 / w
        u = (l0 * UV[0, 0] * iz[0] + l1 * UV[k, 0] * iz[k] + l2 * UV[k + 1, 0] * iz[k + 1]) * z
        v = (l0 * UV[0, 1] * iz[0] + l1 * UV[k, 1] * iz[k] + l2 * UV[k + 1, 1] * iz[k + 1]) * z
        ui = np.floor(u).astype(int) % tw
        vi = np.clip(np.floor(v).astype(int), 0, th - 1)
        c = tex[vi, ui]
        sub = depth[y0:y1 + 1, x0:x1 + 1]
        vis = m & (z < sub)
        blk = color[y0:y1 + 1, x0:x1 + 1]
        if mode == 'opaque':
            vis &= c[..., 3] > 0.1
            blk[vis] = (c[..., :3] * rgb)[vis]
            sub[vis] = z[vis]
            if layer is not None:
                layer[2][y0:y1 + 1, x0:x1 + 1][vis] = (c[..., 3] * alpha)[vis]
        elif mode in ('blend', 'blendz'):
            vis &= c[..., 3] > 0.01
            al = (c[..., 3:4] * alpha)
            blk[vis] = (blk * (1 - al) + c[..., :3] * rgb * al)[vis]
            if mode == 'blendz':
                sub[vis] = z[vis]
        else:
            vis &= c[..., 3] > 0.01
            blk[vis] = np.minimum(1, blk + c[..., :3] * c[..., 3:4] * rgb * alpha)[vis]


# ---------------------------------------------------------------- the set: blocks


FULL = (0, 0, 0, 1, 1, 1)


def block_look(state):
    """(shape boxes, textures {top, side, bottom, front}, mode, emissive) for a block state as the simulator lists it."""
    name = state.split('{')[0].split(':')[1]
    props = dict(kv.split('=') for kv in state.split('{')[1].rstrip('}').split(', ')) if '{' in state else {}
    tx = {'top': name, 'side': name, 'bottom': name}
    shape, mode, glow = [FULL], 'opaque', False
    if name.endswith('_carpet'):
        tx = dict.fromkeys(tx, name.replace('_carpet', '_wool'))
        shape = [(0, 0, 0, 1, 1 / 16, 1)]
    elif name == 'iron_trapdoor':
        f = props.get('facing', 'north')
        shape = [{'north': (0, 0, 13 / 16, 1, 1, 1), 'south': (0, 0, 0, 1, 1, 3 / 16), 'west': (13 / 16, 0, 0, 1, 1, 1),
                  'east': (0, 0, 0, 3 / 16, 1, 1)}[f]] if props.get('open') == 'true' else [(0, 0, 0, 1, 3 / 16, 1)]
    elif name.endswith('stained_glass'):
        mode = 'blend'
    elif name == 'spruce_fence':
        tx = dict.fromkeys(tx, 'spruce_planks')
        shape = [(6 / 16, 0, 6 / 16, 10 / 16, 1, 10 / 16)]
    elif name.startswith('smooth_quartz'):
        tx = dict.fromkeys(tx, 'quartz_block_bottom')
        if name.endswith('slab'):
            shape = [(0, 0, 0, 1, 0.5, 1) if props.get('type') != 'top' else (0, 0.5, 0, 1, 1, 1)]
    elif name == 'smoker':
        tx = {'top': 'smoker_top', 'side': 'smoker_side', 'bottom': 'smoker_bottom',
              'front': 'smoker_front_on' if props.get('lit') == 'true' else 'smoker_front', 'facing': props.get('facing')}
    elif name == 'barrel':
        tx = {'top': 'barrel_top', 'side': 'barrel_side', 'bottom': 'barrel_bottom'}
    elif name == 'sea_lantern':
        glow = True
    elif name == 'campfire':
        tx = {'top': 'campfire_log_lit' if props.get('lit') == 'true' else 'campfire_log', 'side': 'campfire_log', 'bottom': 'campfire_log'}
        shape = [(0, 0, 0, 1, 7 / 16, 1)]
    elif name == 'water_cauldron':
        tx = {'top': 'cauldron_top', 'side': 'cauldron_side', 'bottom': 'cauldron_bottom'}
    elif name.endswith('_stairs'):
        tx = dict.fromkeys(tx, name.replace('_stairs', '_planks'))
        shape = [(0, 0, 0, 1, 0.5, 1), {'east': (0.5, 0.5, 0, 1, 1, 1), 'west': (0, 0.5, 0, 0.5, 1, 1),
                                        'south': (0, 0.5, 0.5, 1, 1, 1), 'north': (0, 0.5, 0, 1, 1, 0.5)}[props.get('facing', 'east')]]
    elif name == 'composter':
        tx = {'top': 'composter_top', 'side': 'composter_side', 'bottom': 'composter_bottom'}
    elif name == 'lantern':
        tx = dict.fromkeys(tx, 'lantern')
        shape = [(5 / 16, 1 / 16, 5 / 16, 11 / 16, 8 / 16, 11 / 16)] if props.get('hanging') == 'true' else [(5 / 16, 0, 5 / 16, 11 / 16, 7 / 16, 11 / 16)]
        glow = True
    elif name == 'iron_bars':
        shape = [(7 / 16, 0, 0, 9 / 16, 1, 1), (0, 0, 7 / 16, 1, 1, 9 / 16)]
    elif name.endswith('_wall_sign'):
        tx = dict.fromkeys(tx, name.replace('_wall_sign', '_planks'))
        f = props.get('facing', 'south')
        shape = [{'south': (0, 4.5 / 16, 0, 1, 12.5 / 16, 2 / 16), 'north': (0, 4.5 / 16, 14 / 16, 1, 12.5 / 16, 1),
                  'east': (0, 4.5 / 16, 0, 2 / 16, 12.5 / 16, 1), 'west': (14 / 16, 4.5 / 16, 0, 1, 12.5 / 16, 1)}[f]]
    return shape, tx, mode, glow


FACES = {  # name: (corner list over the unit box (lo, hi) picks, normal), corners run along u then down v
    'up': ([(1, 1, 1), (0, 1, 1), (0, 1, 0), (1, 1, 0)], (0, 1, 0)),
    'down': ([(1, 0, 0), (0, 0, 0), (0, 0, 1), (1, 0, 1)], (0, -1, 0)),
    'north': ([(1, 1, 0), (0, 1, 0), (0, 0, 0), (1, 0, 0)], (0, 0, -1)),
    'south': ([(0, 1, 1), (1, 1, 1), (1, 0, 1), (0, 0, 1)], (0, 0, 1)),
    'west': ([(0, 1, 0), (0, 1, 1), (0, 0, 1), (0, 0, 0)], (-1, 0, 0)),
    'east': ([(1, 1, 1), (1, 1, 0), (1, 0, 0), (1, 0, 1)], (1, 0, 0)),
}
NEIGHBOUR = {'up': (0, 1, 0), 'down': (0, -1, 0), 'north': (0, 0, -1), 'south': (0, 0, 1), 'west': (-1, 0, 0), 'east': (1, 0, 0)}


def set_polys(blocks):
    """Static polygons of the set: (P, UV, tex, rgb, mode)."""
    full = set()
    looks = {}
    for x, y, z, st in blocks:
        looks[(x, y, z)] = block_look(st)
        sh, _, mode, _ = looks[(x, y, z)]
        if sh == [FULL] and mode == 'opaque':
            full.add((x, y, z))
    polys = []
    for (x, y, z), (shape, tx, mode, glow) in looks.items():
        for box in shape:
            lo, hi = np.array(box[:3]), np.array(box[3:])
            for fname, (corners, n) in FACES.items():
                if box == FULL:
                    nb = tuple(np.add((x, y, z), NEIGHBOUR[fname]))
                    if nb in full:
                        continue
                pts = np.array([[(hi if c[i] else lo)[i] for i in range(3)] for c in corners], float) + (x, y, z)
                key = 'top' if fname == 'up' else 'bottom' if fname == 'down' else 'side'
                if 'front' in tx and fname == tx.get('facing'):
                    key = 'front'
                tex = Tex.block(tx[key])
                # texture coords from the face's own extent in the block (so slabs and panels show the right part)
                ax = {'up': (0, 2), 'down': (0, 2), 'north': (0, 1), 'south': (0, 1), 'west': (2, 1), 'east': (2, 1)}[fname]
                local = pts - (x, y, z)
                uv = np.stack([local[:, ax[0]] * 16, (1 - local[:, ax[1]]) * 16 if ax[1] == 1 else local[:, ax[1]] * 16], -1)
                if fname in ('north', 'east'):
                    uv[:, 0] = 16 - uv[:, 0]
                if glow:
                    rgb = np.ones(3, np.float32)
                else:
                    rgb = light_rgb(block_level(pts.mean(0) + np.array(n) * 0.5))[0] * face_shade(np.array(n, float))
                polys.append((pts, uv, tex, rgb, mode))
    return polys


# ---------------------------------------------------------------- the lot and the road, per pixel


def ground(view):
    d = view.rays()
    dy = d[..., 1]
    with np.errstate(divide='ignore', invalid='ignore'):
        t = (64.0 - view.eye[1]) / dy
    ok = (dy < -1e-4) & (t > 0)
    p = view.eye[None, None] + d * t[..., None]
    x, z = p[..., 0], p[..., 2]
    bx, bz = np.floor(x).astype(int), np.floor(z).astype(int)
    d_road = np.abs(bx + 0.5 - 13.5)
    lot = (bx >= -48) & (bx <= 64) & (bz >= -44) & (bz <= 88)
    road = d_road < 6
    ok &= (lot | (road & (bz <= 260)))
    path = (d_road < 2.2) & (bz > 1)
    worn = (bx >= -3) & (bx <= 18) & (bz >= -4) & (bz <= 13)
    h = (bx * 73856093 ^ bz * 19349663) & 0xffff
    coarse = (worn & (h % 3 == 0) & ~path) | (path & (h % 7 == 0))
    ui = np.clip((np.floor((x - bx) * 16)).astype(int), 0, 15)
    vi = np.clip((np.floor((z - bz) * 16)).astype(int), 0, 15)
    col = Tex.block('grass_block_top')[vi, ui, :3] * GRASS_TINT
    col = np.where(path[..., None], Tex.block('dirt_path_top')[vi, ui, :3], col)
    col = np.where(coarse[..., None], Tex.block('coarse_dirt')[vi, ui, :3], col)
    lv = block_level(p.reshape(-1, 3) + [0, 0.5, 0]).reshape(p.shape[:2])
    col = col * light_rgb(lv)
    zc = t  # forward component of d is 1: t is the camera depth
    vis = ok & (zc < view.depth)
    view.color[vis] = col[vis]
    view.depth[vis] = zc[vis]


def sky(view, rng_stars):
    d = view.rays()
    d = d / np.linalg.norm(d, axis=-1, keepdims=True)
    up = np.clip(d[..., 1], -1, 1)
    top, horizon = np.array([0.012, 0.016, 0.04]), np.array([0.05, 0.065, 0.11])
    k = np.clip(up, 0, 1)[..., None] ** 0.5
    view.color[:] = horizon * (1 - k) + top * k
    # stars
    dots = view.cam(view.eye + rng_stars * 100)
    for (cx, cy, cz), b in zip(dots, np.linspace(0.4, 1, len(dots))):
        if cz <= 0:
            continue
        px, py = int(view.W / 2 + view.focal * cx / cz), int(view.H / 2 - view.focal * cy / cz)
        if 0 <= px < view.W and 0 <= py < view.H:
            view.color[py, px] = np.maximum(view.color[py, px], b * 0.8)
    # the moon: overhead at midnight, a little to the south
    md = np.array([0.0, 1.0, 0.087])
    md /= np.linalg.norm(md)
    cos = d @ md
    disc = cos > math.cos(math.radians(3.2))
    halo = np.clip((cos - math.cos(math.radians(12))) / (1 - math.cos(math.radians(12))), 0, 1) ** 3 * 0.25
    view.color += halo[..., None] * np.array([0.7, 0.75, 0.9])
    view.color[disc] = np.array([0.93, 0.94, 0.86])


def fog(view):
    zc = view.depth
    k = np.clip((zc - 48) / (110 - 48), 0, 1)[..., None]
    k[np.isinf(zc)] = 0
    view.color[:] = view.color * (1 - k) + np.array([0.05, 0.065, 0.11]) * k


# ---------------------------------------------------------------- geo models and their animations


def cube_faces(c):
    """(corners 4x3 in model px at rest, uv 4x2) per face of a cube (its own rotation applied), as geo_render.quads."""
    o, s = np.array(c['origin'], float), np.array(c['size'], float)
    inf = c.get('inflate', 0)
    lo, hi = o - inf, o + s + inf
    w, h, d = (max(1, int(round(v))) if v >= 1 else (1 if v > 0 else 0) for v in s)
    if isinstance(c['uv'], dict):
        r = {k: (f['uv'][0], f['uv'][1], f['uv'][0] + f['uv_size'][0], f['uv'][1] + f['uv_size'][1]) for k, f in c['uv'].items()}
    else:
        u, v = c['uv']
        r = {'up': (u + d, v, u + d + w, v + d), 'down': (u + d + w, v, u + d + 2 * w, v + d),
             'east': (u, v + d, u + d, v + d + h), 'north': (u + d, v + d, u + d + w, v + d + h),
             'west': (u + d + w, v + d, u + 2 * d + w, v + d + h), 'south': (u + 2 * d + w, v + d, u + 2 * d + 2 * w, v + d + h)}
    x0, y0, z0 = lo
    x1, y1, z1 = hi
    fs = {'north': [(x1, y1, z0), (x0, y1, z0), (x0, y0, z0), (x1, y0, z0)],
          'south': [(x0, y1, z1), (x1, y1, z1), (x1, y0, z1), (x0, y0, z1)],
          'east': [(x0, y1, z0), (x0, y1, z1), (x0, y0, z1), (x0, y0, z0)],
          'west': [(x1, y1, z1), (x1, y1, z0), (x1, y0, z0), (x1, y0, z1)],
          'up': [(x1, y1, z1), (x0, y1, z1), (x0, y1, z0), (x1, y1, z0)],
          'down': [(x1, y0, z0), (x0, y0, z0), (x0, y0, z1), (x1, y0, z1)]}
    out = []
    for k, pts in fs.items():
        if k not in r:
            continue
        p = np.array(pts, float)
        if 'rotation' in c:
            pv = np.array(c['pivot'], float)
            p = (PS.rot(*c['rotation']) @ (p - pv).T).T + pv
        a, b, cc, dd = r[k]
        out.append((p, np.array([(a, b), (cc, b), (cc, dd), (a, dd)], float)))
    return out


class Rig:
    def __init__(self, geo, tex, anims):
        g = json.load(open(os.path.join(ASSETS, 'geo/entity/%s.geo.json' % geo)))['minecraft:geometry'][0]
        self.bones = {b['name']: b for b in g['bones']}
        self.order = [b['name'] for b in g['bones']]
        self.faces = {n: [f for c in b.get('cubes', []) for f in cube_faces(c)] for n, b in self.bones.items()}
        self.tex = Tex.papon('textures/entity/%s.png' % tex)
        th, tw = self.tex.shape[:2]
        self.uvscale = np.array([tw / g['description']['texture_width'], th / g['description']['texture_height']])
        self.anims = json.load(open(os.path.join(ASSETS, 'animations/entity/%s.animation.json' % anims)))['animations']
        self.prefix = 'animation.%s.' % anims

    def pose(self, clip, secs, hidden=(), face=None):
        """Bone matrices (model px, geo space) and whether each is drawn. {@code face}: bone -> the nine channels OfrendaFace set
        (rotation, position, scale in the animation files' convention), which replace the clip's, as client/FinaleFace does."""
        anim = self.anims.get(self.prefix + clip, {'bones': {}})
        length, loop = anim.get('animation_length', 0), anim.get('loop') is True
        M, vis = {}, {}

        def world(name):
            if name in M:
                return M[name]
            b = self.bones[name]
            ch = anim['bones'].get(name, {})
            r = AP.channel(ch['rotation'], secs, length, loop) if 'rotation' in ch else np.zeros(3)
            p = AP.channel(ch['position'], secs, length, loop) if 'position' in ch else np.zeros(3)
            s = AP.channel(ch['scale'], secs, length, loop) if 'scale' in ch else np.ones(3)
            if face and name in face:
                f = face[name]
                r, p, s = np.array(f[0:3], float), np.array(f[3:6], float), np.array(f[6:9], float)
            r = r + np.array(b.get('rotation', [0, 0, 0]), float)
            piv = np.array(b['pivot'], float)
            L = np.eye(4)
            L[:3, :3] = PS.rot(*r) @ np.diag(s)
            L[:3, 3] = piv - L[:3, :3] @ piv + p * [-1, 1, 1]
            parent = b.get('parent')
            M[name] = (world(parent) if parent else np.eye(4)) @ L
            vis[name] = (vis[parent] if parent else True) and float(np.abs(s).min()) > 1e-3 and name not in hidden
            return M[name]

        for n in self.order:
            world(n)
        return M, vis

    def polys(self, entity, clip, secs, hidden=(), face=None):
        """World polygons (P, UV texels) of the posed rig; entity = T(at) Ry(180-yaw) S(scale)."""
        M, vis = self.pose(clip, secs, hidden, face)
        E = entity @ S(1 / 16) @ MIR
        out = []
        for n in self.order:
            if not vis[n]:
                continue
            m = E @ M[n]
            for p, uv in self.faces[n]:
                out.append((apply(m, p), uv * self.uvscale))
        return out, M

    def bone_game(self, M, name):
        """The bone's matrix in GeckoLib's model space (x mirrored), px."""
        return MIR @ M[name] @ MIR

    def pivot_game(self, name):
        p = self.bones[name]['pivot']
        return (-p[0], p[1], p[2])


# ---------------------------------------------------------------- the altar's props (meshes/finale_*.json)


class Mesh:
    def __init__(self, name):
        m = json.load(open(os.path.join(ASSETS, 'meshes/finale_%s.json' % name)))
        pos = np.array(m['positions'], float).reshape(-1, 3) / 16
        pos[:, 0] *= -1
        uv = np.array(m['uvs'], float).reshape(-1, 2)
        uv[:, 1] = 1 - uv[:, 1]
        self.tex = Tex.papon(m['texture'].split(':')[1])
        th, tw = self.tex.shape[:2]
        uv = uv * [tw, th]
        idx = np.array(m['indices'], int)
        groups = m.get('groups', {})
        glow = groups.get('glow', [0, 0])
        self.quads = []
        for i in range(0, len(idx), 4):
            q = idx[i:i + 4]
            self.quads.append((pos[q], uv[q], glow[0] <= i < glow[0] + glow[1]))

    def polys(self, m):
        return [(apply(m, p), uv, g) for p, uv, g in self.quads]


# ---------------------------------------------------------------- the scene


class Scene:
    def __init__(self, tl, W, H):
        self.tl, self.W, self.H = tl, W, H
        self.set = set_polys(tl['set'])
        self.ghost = Rig('papon_ascended', 'finale_ghost', 'papon_finale')
        self.mourner = Rig('finale_mourner', 'finale_mourner', 'papon_mourner')
        self.van = Rig('caravan', 'caravan', 'papon_npc')
        self.van_glow = Tex.papon('textures/entity/caravan_glowmask.png')
        self.meshes = {n: Mesh(n) for n in ('altar', 'frame', 'toque', 'mustache', 'plate', 'flower', 'ticket', 'flag', 'hanky')}
        rng = np.random.default_rng(3)
        st = rng.normal(size=(500, 3))
        st[:, 1] = np.abs(st[:, 1]) + 0.08
        self.stars = st / np.linalg.norm(st, axis=1, keepdims=True)
        self.lang = json.load(open(os.path.join(ASSETS, 'lang/en_us.json')))
        try:
            self.font = ImageFont.truetype('/System/Library/Fonts/Helvetica.ttc', max(12, H // 24))
            self.small = ImageFont.truetype('/System/Library/Fonts/Menlo.ttc', max(9, H // 40))
            self.card = ImageFont.truetype('/System/Library/Fonts/Helvetica.ttc', max(16, H // 14))
        except OSError:
            self.font = self.small = self.card = ImageFont.load_default()

    def prop(self, view, name, at, yaw, pitch, roll, scale, level, alpha=1.0, extra=None):
        m = extra if extra is not None else T(*at) @ Ry(yaw) @ Rx(pitch) @ Rz(roll) @ S(scale)
        rgb = light_rgb(np.array([level]))[0]
        mesh = self.meshes[name]
        for p, uv, glow in mesh.polys(m):
            n = np.cross(p[1] - p[0], p[3] - p[0])
            c = np.ones(3) if glow else rgb * face_shade(n)
            raster(view, p, uv, mesh.tex, c, 'opaque' if alpha >= 0.999 else 'blend', alpha)

    def actor(self, view, rig, polys, level, tex=None, see=None):
        """Draws a posed rig: opaque, or see-through (see = (tint rgb, alpha)) through its own layer."""
        rgb = light_rgb(np.array([level]))[0]
        tex = rig.tex if tex is None else tex
        if see is None:
            for p, uv in polys:
                n = np.cross(p[1] - p[0], p[3] - p[0])
                raster(view, p, uv, tex, rgb * face_shade(n), 'opaque')
            return
        # as entityTranslucent draws it: faces in the rig's order, each blended over what is there, writing depth (so a face
        # drawn after one in front of it is hidden, one drawn after one behind it lies over it)
        tint, alpha = see
        for p, uv in polys:
            n = np.cross(p[1] - p[0], p[3] - p[0])
            raster(view, p, uv, tex, rgb * face_shade(n) * tint, 'blendz', alpha)

    def draw_van(self, view, fr):
        v = fr['van']
        E = T(*v['at']) @ Ry(180 - v['yaw'])
        polys, _ = self.van.polys(E, '', 0)
        lv = block_level(np.array(v['at']) + [0, 1, 0])[0]
        self.actor(view, self.van, polys, lv, see=(np.array(VAN_TINT), VAN_ALPHA))
        if v['engine'] and v['engineFor'] > 3:
            for p, uv in polys:
                raster(view, p, uv, self.van_glow, np.ones(3), 'add', 0.9)

    def draw_ghost(self, view, fr, t):
        g = fr['ghost']
        if g['shown']:
            E = T(*g['at']) @ Ry(180 - g['yaw']) @ S(g['scale'])
            polys, M = self.ghost.polys(E, g['clip'], max(0, t - g['clipFrom']) / 20, face=fr.get('ghostFace'))
            lv = max(12, block_level(np.array(g['at']) + [0, 0.5, 0])[0])
            self.actor(view, self.ghost, polys, lv, see=(np.array(GHOST_TINT), GHOST_ALPHA))
            if g.get('hold') == 'ticket':
                G = self.ghost.bone_game(M, 'hand_l')
                px, py, pz = self.ghost.pivot_game('hand_l')
                k = (T(*g['at']) @ Ry(180 - g['yaw']) @ S(g['scale'] / 16) @ G @ T(px, py - 3, pz - 1.5) @ Rx(-70) @ S(TICKET_IN_HAND)
                     @ T(0, -3, 0))
                self.prop(view, 'ticket', None, 0, 0, 0, 1, lv, alpha=0.72, extra=k @ S(16))

    def frame(self, fr):
        W, H = self.W, self.H
        view = View(W, H, fr['eye'], fr['aim'], fr['fov'], fr.get('roll', 0))
        t = fr['t']
        sky(view, self.stars)
        ground(view)
        trans = []
        for P, UV, tex, rgb, mode in self.set:
            if mode == 'opaque':
                raster(view, P, UV, tex, rgb, mode)
            else:
                trans.append((P, UV, tex, rgb))
        an = self.tl['anchors']
        lit = block_level(np.array(an['altar']) + [0, 0, 1])[0]
        self.prop(view, 'altar', an['altar'], 0, 0, 0, 1, lit)
        glow = fr.get('glow', 0)
        self.prop(view, 'frame', an['photo'], 0, -6, 0, 1, max(lit, 15 * glow))
        self.prop(view, 'toque', an['toque'], 18, 0, 0, 0.8, lit)
        self.prop(view, 'mustache', an['mustache'], -14, 0, 0, 1, lit)
        if fr.get('plate'):
            self.prop(view, 'plate', an['plate'], 8, 0, 0, 0.8, lit)
        if fr.get('flower'):
            self.prop(view, 'flower', an['flower'], 64, 90, 0, 1, lit)
        tk = fr['ticket']
        if tk['shown']:
            self.prop(view, 'ticket', np.add(tk['at'], [0, 0.02, 0]), tk['yaw'], tk['pitch'], tk['roll'], 0.6,
                      max(lit, block_level(np.array(tk['at']))[0]))
        if fr.get('flagDown'):
            self.prop(view, 'flag', an['dropped_flag'], 30, 90, 0, 0.66, lit)
        # the mourners
        for name, m in fr['mourners'].items():
            if not m['shown']:
                continue
            held = m.get('hold') or ''
            hidden = {1: ('cap',), 2: ('sombrero',)}.get(m['hat'], ('sombrero', 'cap'))
            hidden += tuple(b for b in ('candle', 'taco') if b != held)
            E = T(*m['at']) @ Ry(180 - m['yaw']) @ S(m['size'])
            polys, M = self.mourner.polys(E, m['clip'], max(0, t - m['clipFrom']) / 20, hidden, fr.get('mournerFaces', {}).get(name))
            lv = block_level(np.array(m['at']) + [0, 0.5, 0])[0]
            self.actor(view, self.mourner, polys, lv)
            if held and held not in ('candle', 'taco'):
                G = self.mourner.bone_game(M, 'arm_r')
                px, py, pz = self.mourner.pivot_game('arm_r')
                k = T(*m['at']) @ Ry(180 - m['yaw']) @ S(m['size'] / 16) @ G @ T(px - 2, py - 7, -1)
                if held == 'plate':
                    k = k @ T(1.5, 0, -4) @ S(0.7)
                elif held == 'hanky':
                    k = k @ S(0.9)
                self.prop(view, held, None, 0, 0, 0, 1, lv, extra=k @ S(16))
        # the van and him, both see-through: drawn as OfrendaScript does (the farther first; in the van, him first)
        v, g = fr['van'], fr['ghost']
        ghost_first = in_van(self.tl, t) or dist2(g['at'], fr['eye']) > dist2(np.add(v['at'], [0, 1, 0]), fr['eye'])
        if ghost_first:
            self.draw_ghost(view, fr, t)
        self.draw_van(view, fr)
        if not ghost_first:
            self.draw_ghost(view, fr, t)
        # glass last, far to near
        trans.sort(key=lambda q: -float(view.cam(q[0].mean(0, keepdims=True))[0, 2]))
        for P, UV, tex, rgb in trans:
            raster(view, P, UV, tex, rgb, 'blend')
        fog(view)
        # the rise's flash
        cues = self.tl['cues']
        fl = math.exp(-max(0, t - cues['rise']) / 6) * 0.35 if t >= cues['rise'] else 0
        if fl > 0.004:
            view.color[:] = view.color * (1 - fl) + np.array([1, 0.94, 0.78]) * fl
        img = (np.clip(view.color, 0, 1) * 255).astype(np.uint8)
        return self.overlay(Image.fromarray(img), fr)

    def overlay(self, img, fr):
        W, H = img.size
        t = fr['t']
        black = fr.get('black', 0)
        if black > 0.002:
            img = Image.blend(img, Image.new('RGB', img.size, 0), min(1, black))
        d = ImageDraw.Draw(img)
        card = fr.get('card', 0)
        if card > 0.02:
            text = self.lang['cine.papon.finale.days_later']
            v = int(255 * card)
            d.text((W / 2, H / 2), text, fill=(v, v, v), font=self.card, anchor='mm')
        for ln in self.tl['lines']:
            if ln['at'] <= t < ln['at'] + ln['ticks'] + 16:
                text = self.lang['speech.papon.boss2.' + ln['id']]
                y = H - H // 7
                tw = d.textlength('Papon: ' + text, font=self.font)
                d.rectangle((W / 2 - tw / 2 - 8, y - H // 36 - 6, W / 2 + tw / 2 + 8, y + H // 36 + 6), fill=(0, 0, 0))
                x = W / 2 - tw / 2
                d.text((x, y), 'Papon: ', fill=(255, 196, 60), font=self.font, anchor='lm')
                d.text((x + d.textlength('Papon: ', font=self.font), y), text, fill=(255, 255, 255), font=self.font, anchor='lm')
        take = next((k for k in self.tl['takes'] if k['from'] <= t < k['to']), None)
        info = 't %4d  %5.1fs  %s %s  fov %.0f%s' % (t, t / 20, take['name'] if take else '-', take['size'] if take else '',
                                                     fr['fov'], '  CUT' if fr.get('cut') else '')
        d.text((6, 4), info, fill=(255, 255, 120) if fr.get('cut') else (200, 200, 200), font=self.small)
        return img


# ---------------------------------------------------------------- workers

_scene = None


def _init(tl_path, W, H):
    global _scene
    _scene = Scene(json.load(open(tl_path)), W, H)


def _render(job):
    i, fr, path = job
    _scene.frame(fr).save(path)
    return i


# ---------------------------------------------------------------- sound


def vanilla_sound(event):
    """A vanilla sound event's first file from the launcher's assets, or None."""
    idx_dir = os.path.join(MC_ASSETS, 'indexes')
    for idx in ('5.json', '5 2.json'):
        p = os.path.join(idx_dir, idx)
        if not os.path.exists(p):
            continue
        objs = json.load(open(p))['objects']
        sj = objs.get('minecraft/sounds.json')
        if not sj:
            continue
        h = sj['hash']
        sounds = json.load(open(os.path.join(MC_ASSETS, 'objects', h[:2], h)))
        ev = sounds.get(event)
        if not ev:
            return None
        s = ev['sounds'][0]
        name = s if isinstance(s, str) else s['name']
        o = objs.get('minecraft/sounds/%s.ogg' % name.split(':')[-1])
        if o:
            return os.path.join(MC_ASSETS, 'objects', o['hash'][:2], o['hash'])
    return None


def papon_sound(rel):
    return os.path.join(ASSETS, 'sounds', rel + '.ogg')


def audio(tl, t0, t1, out):
    """The scene's sound (OfrendaScript.build's cues) mixed to one file."""
    c = tl['cues']
    s0 = t0 / 20
    inputs, filters, labels = [], [], []

    def add(path, at_tick, vol=1.0, pitch=1.0, loop=False, env=None):
        if not path or not os.path.exists(path):
            print('  (no sound file: %s)' % path)
            return
        i = len(labels)
        labels.append('[a%d]' % i)
        inputs.extend((['-stream_loop', '-1'] if loop else []) + ['-i', path])
        ch = '[%d:a]aformat=sample_rates=44100:channel_layouts=stereo' % i
        if pitch != 1.0:
            ch += ',asetrate=%d,aresample=44100' % int(44100 * pitch)
        start = at_tick / 20 - s0
        if loop:
            ch += ',atrim=0:%.3f' % max(0.1, (t1 - max(at_tick, t0)) / 20)
        if start < 0:
            ch += ',atrim=start=%.3f,asetpts=PTS-STARTPTS' % -start
            start = 0
        ch += ',volume=%.3f' % vol
        ch += ',adelay=%d|%d' % (int(start * 1000), int(start * 1000))
        if env:
            ch += ",volume='%s':eval=frame" % env
        filters.append(ch + '[a%d]' % i)

    def ramp(a, b):  # Cam.ramp over ticks, as an expression of the output time in seconds
        return 'clip((t+%.3f-%.3f)/%.3f,0,1)' % (s0, a / 20, (b - a) / 20)

    fade = '(1-%s)' % ramp(c['fade_out'], c['fade_out'] + 46)
    # Ofrenda.duck: the night ducks under each of his lines (in over 4 ticks, out over 6)
    duck = '*'.join("(1-0.55*min(%s,1-%s))" % (ramp(l['at'] - 4, l['at']), ramp(l['at'] + l['ticks'], l['at'] + l['ticks'] + 6)) for l in tl['lines']) or '1'
    add(papon_sound('finale/night'), max(c['crickets'], t0), 0.6, loop=True, env='%s*%s*%s' % (ramp(c['crickets'], c['crickets'] + 60), fade, duck))
    add(vanilla_sound('block.amethyst_block.resonate'), c['glow'], 1.0, 0.6)
    add(vanilla_sound('particle.soul_escape'), c['rise'], 1.0, 0.8)
    add(vanilla_sound('block.beacon.activate'), c['rise'], 0.6, 1.6)
    add(vanilla_sound('item.book.page_turn'), c['take'], 1.0, 1.2)
    frames = {int(f['t']): f for f in tl['frames']}

    def heard(at, pos):                      # LINEAR attenuation over 16 blocks x the volume (OfrendaScript.VOICE 1.6), gain <= 1
        f = frames.get(int(at))
        d = math.dist(pos, f['eye']) if f else 4.0
        return max(0.0, 1 - d / (16 * 1.6))

    for ln in tl['lines']:
        f = frames.get(int(ln['at']))
        face = f['ghost']['at'] if f else [0, 0, 0]
        add(papon_sound('voice/boss2/' + ln['id']), ln['at'], heard(ln['at'], np.add(face, [0, 1.6, 0])))
    for q in tl.get('sounds', []):          # the mourners (Ofrenda.CUES), ducked under his voice (Ofrenda.duck)
        ns, name = q['sound'].split(':')
        f = frames.get(int(q['at']))
        add(papon_sound(name.replace('.', '/', 1)) if ns == 'papon' else vanilla_sound(name), q['at'],
            q['volume'] * (f.get('duck', 1) if f else 1), q['pitch'])
    add(papon_sound('caravan/door_close'), c['door'], 0.8)
    add(papon_sound('caravan/start'), c['start'], 1.0)
    add(papon_sound('caravan/drive'), c['drive'] - 6, 0.8, loop=True, env='(1-%s)' % ramp(c['fade_out'] - 20, c['fade_out'] + 46))
    # only what starts inside the range plays (one-shots before it are skipped by adelay's negative start trim)
    mix = ''.join(labels) + 'amix=inputs=%d:normalize=0:duration=longest,atrim=0:%.3f[out]' % (len(labels), (t1 - t0) / 20)
    cmd = ['ffmpeg', '-y', '-loglevel', 'error'] + inputs + ['-filter_complex', ';'.join(filters + [mix]), '-map', '[out]', out]
    subprocess.run(cmd, check=True)


# ---------------------------------------------------------------- the contact sheet


def sheet(tl, frames_dir, t0, t1, fps, out, W, H):
    picks = []
    for k in tl['takes']:
        a, b = max(k['from'], t0), min(k['to'], t1)
        if a < b:
            picks.append(((a + b) // 2, k['name']))
    for ln in tl['lines']:
        if t0 <= ln['at'] + ln['ticks'] // 2 < t1:
            picks.append((ln['at'] + ln['ticks'] // 2, ln['id'].replace('finale_', '"') + '"'))
    picks.sort()
    step = 20 / fps
    cols = 5
    tw, th = W // 2, H // 2
    rows = (len(picks) + cols - 1) // cols
    img = Image.new('RGB', (cols * tw, rows * (th + 14)), (20, 20, 20))
    d = ImageDraw.Draw(img)
    for n, (t, label) in enumerate(picks):
        i = int(round((t - t0) / step))
        p = os.path.join(frames_dir, '%05d.png' % i)
        if not os.path.exists(p):
            continue
        x, y = (n % cols) * tw, (n // cols) * (th + 14)
        img.paste(Image.open(p).resize((tw, th)), (x, y + 14))
        d.text((x + 3, y + 1), '%s  t%d' % (label, t), fill=(230, 230, 230))
    img.save(out)


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument('--fps', type=int, default=20)
    ap.add_argument('--size', default='640x360')
    ap.add_argument('--from', dest='t0', type=int, default=0)
    ap.add_argument('--to', dest='t1', type=int, default=None)
    ap.add_argument('--jobs', type=int, default=max(1, (os.cpu_count() or 2) - 1))
    ap.add_argument('--no-audio', action='store_true')
    ap.add_argument('--no-video', action='store_true')
    ap.add_argument('--frame', type=int, default=None, help='render one tick to build/finale/frame_<t>.png and stop')
    ap.add_argument('--draft', action='store_true', help='10 fps at 480x270 (about 4x faster), for checking timing')
    ap.add_argument('--take', default=None, help='only these takes (first to last of a comma list), e.g. --take rise,scream')
    a = ap.parse_args()
    if a.draft:
        a.fps, a.size = 10, '480x270'
    W, H = (int(v) for v in a.size.split('x'))
    tl = json.load(open(TIMELINE))
    frames = tl['frames']
    if a.take:
        names = a.take.split(',')
        ks = [k for k in tl['takes'] if k['name'] in names]
        if not ks:
            sys.exit('no take named ' + a.take + ': ' + ', '.join(k['name'] for k in tl['takes']))
        a.t0, a.t1 = min(k['from'] for k in ks), max(k['to'] for k in ks)
    if a.frame is not None:
        _init(TIMELINE, W, H)
        p = os.path.join(OUT, 'frame_%d.png' % a.frame)
        _scene.frame(frames[a.frame]).save(p)
        print(p)
        return
    t1 = a.t1 if a.t1 is not None else tl['end']
    step = 20 / a.fps
    ticks = [int(round(a.t0 + i * step)) for i in range(int((t1 - a.t0) / step))]
    fdir = os.path.join(OUT, 'animatic')
    os.makedirs(fdir, exist_ok=True)
    for f in os.listdir(fdir):
        os.remove(os.path.join(fdir, f))
    jobs = [(i, frames[t], os.path.join(fdir, '%05d.png' % i)) for i, t in enumerate(ticks) if t < len(frames)]
    print('rendering %d frames (%dx%d, %d fps) on %d workers' % (len(jobs), W, H, a.fps, a.jobs))
    with mp.Pool(a.jobs, _init, (TIMELINE, W, H)) as pool:
        for n, _ in enumerate(pool.imap_unordered(_render, jobs, chunksize=4)):
            if n % 100 == 0:
                print('  %d/%d' % (n, len(jobs)), flush=True)
    sheet(tl, fdir, a.t0, t1, a.fps, os.path.join(OUT, 'act1_sheet.png'), W, H)
    wav = os.path.join(OUT, 'act1_audio.wav')
    if not a.no_audio:
        audio(tl, a.t0, t1, wav)
    if not a.no_video:
        mp4 = os.path.join(OUT, 'act1_animatic.mp4')
        cmd = ['ffmpeg', '-y', '-loglevel', 'error', '-framerate', str(a.fps), '-i', os.path.join(fdir, '%05d.png')]
        if not a.no_audio:
            cmd += ['-i', wav, '-c:a', 'aac', '-b:a', '160k', '-shortest']
        cmd += ['-c:v', 'libx264', '-pix_fmt', 'yuv420p', '-crf', '20', mp4]
        subprocess.run(cmd, check=True)
        print(mp4)
    print(os.path.join(OUT, 'act1_sheet.png'))


if __name__ == '__main__':
    main()
