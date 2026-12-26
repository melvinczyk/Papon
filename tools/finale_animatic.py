#!/usr/bin/env python3.11
"""The finale's Act I as an animatic, without starting Minecraft: every frame of the scene's own timeline, drawn from the real
assets, with its sound.

  tools/finale_sim.sh                                 # writes build/finale/act1_timeline.json (the camera, every actor, every effect)
  python3.11 tools/finale_animatic.py [--draft] [--take a,b] [--line finale_late] [--fps 20|40] [--size 1280x720] [--from T] [--to T]
                                      [--frame T[,T...]] [--strip T,T,...] [--jobs N] [--no-audio] [--no-video] [--clean]

Out: build/finale/act1_animatic.mp4 (with audio) and act1_sheet.png (one frame per take and per line); --frame writes
frame_<t>.png, --strip one picture of several moments side by side (the quick way to check a gag's poses). The whole act takes
about a minute at 1280x720, a --draft (480x270, 10 fps) a few seconds: the drawing is tools/finale_raster.py, compiled.
Trying things in seconds: --cam "EYE>TARGET[@FOV]" (with --frame/--strip: marks ghost, van, skyline, rope:NAME or x,y,z, each with
+dx,dy,dz) draws from that camera and prints the Java Cam.look line to paste into OfrendaCamera; --clip g_name[,g_name] --poses N
draws his clip from three sides (build/finale/clip_<name>.png) straight from the animation file, no simulation needed. After a Java
change to one stretch, `tools/finale_sim.sh --take NAME` re-simulates only that take's chunk of the timeline.

The timeline is what the game plays (OfrendaBlocking + OfrendaCamera + OfrendaFx evaluated by the simulator), so the framing,
blocking and timing here are the game's; the look is close:
  - the truck from the simulator's block list (the template + the shutters), vanilla block textures from the game jar
    ($PAPON_MC_JAR or the CurseForge install), simple block shapes, smooth light and corner shade; no long grass or marigolds;
  - the actors posed from their GeckoLib animations the way GeckoLib does (rest + keyed rotation, X mirrored, Y(180 - yaw)),
    blended into each new clip over BLEND ticks from the pose they were in, as its controller does (decompiled: it holds the clip
    at its first key while it blends, so OfrendaScript asks for a clip BLEND ticks early);
  - the altar props from meshes/finale_*.json, the lights, petals and flames from the timeline's own "fx";
  - night light: sky light at night plus the altar's candle light blocks (level 11), Minecraft's light curve at 50% brightness,
    the game's round entity shadows; the moon and stars approximate.
"""
import argparse
import hashlib
import functools
import gc
import inspect
import threading
import json
import mmap
import re
import glob
import math
import multiprocessing as mp
import os
import pickle
import subprocess
import sys
import time
import zipfile
from bisect import bisect_right
from io import BytesIO

import numpy as np
from PIL import Image, ImageDraw, ImageFont

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import anim_preview as AP  # noqa: E402
import finale_raster as R  # noqa: E402
import finale_mobs as MOBS  # noqa: E402
import pose_solver as PS  # noqa: E402
import mob_meshes as MM  # noqa: E402

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
ASSETS = os.path.join(ROOT, 'src/main/resources/assets/papon')
OUT = os.path.join(ROOT, 'build/finale')
TIMELINE = os.path.join(OUT, 'act1_timeline.json')
MC_JARS = [os.environ.get('PAPON_MC_JAR', ''),
           os.path.expanduser('~/Documents/curseforge/minecraft/Install/versions/1.20.1/1.20.1.jar'),
           os.path.expanduser('~/.gradle/caches/forge_gradle/minecraft_repo/versions/1.20.1/client-extra.jar')]
MC_ASSETS = os.path.expanduser('~/Documents/curseforge/minecraft/Install/assets')
# keep in step with client/FinaleActorRenderer (GR GG GB GA) and CaravanRenderer's ghost colour
GHOST_TINT, GHOST_ALPHA = (1.0, 1.0, 1.0), 0.86
VAN_TINT, VAN_ALPHA = (0.62, 0.88, 1.0), 0.62
VAN_LIGHT = 11                               # OfrendaScript.VAN_LIGHT: it shines a little too
BLEND = 3                      # OfrendaBlocking.BLEND
RUMP_BACK, RUMP_UP = 0.5, 0.375                # Road.RUMP_BACK/RUMP_UP: a pig sits up about its rump
FILM = 3.5                     # OfrendaScript.FILM
PIG_WALK = math.hypot(6.0, 1.6)  # Road.PIG_FROM to the pig's mark: how far it wanders in
SHADOW = 0.55                  # the mourners' shadowRadius


class Frames:
    """The timeline's frames, two a tick, in chunks (act1_frames_<k>.json: a JSON list, a frame a line). Only the frame asked for is read and parsed
    (its line, off a mapped file): a chunk is 38 MB, and every worker used to load them whole. The show's (Act IV) are on whole ticks and only what
    is in the picture: the half tick after one is the same, and what it leaves out is the base frame's."""

    def __init__(self, tl, kind='frames'):
        self.kind = kind
        self.n, self.chunk, self.base = int(tl['end'] * 2), tl['chunk'], tl.get('base', {})
        self.maps, self.lines, self.got, self.last = {}, {}, {}, tl['chunks'] - 1

    def __len__(self):
        return self.n

    def index(self, k):
        """Where each frame's line is in chunk k: {twice its tick: (from, to)}."""
        if k not in self.lines:
            with open(os.path.join(OUT, 'act1_%s_%d.json' % (self.kind, k)), 'rb') as f:
                m = mmap.mmap(f.fileno(), 0, access=mmap.ACCESS_READ)
            at, out = 0, {}
            while at < len(m):
                e = m.find(b'\n', at)
                e = len(m) if e < 0 else e
                h = re.match(rb'\{"t":([-\d.]+)', m[at:at + 24])
                if h:
                    out[round(float(h.group(1)) * 2)] = (at, e)
                at = e + 1
            self.maps[k], self.lines[k] = m, out
        return self.lines[k]

    def find(self, i):
        """The frame that stands for number i (its own, or the whole tick's before it), or None."""
        i = max(0, min(self.n - 1, i if i >= 0 else self.n + i))
        for j in (i, i - 1, i - 2, i + 1):
            if j in self.index(max(0, min(self.last, int(j / 2 // self.chunk)))):
                return j
        return None

    def raw(self, j):
        k = max(0, min(self.last, int(j / 2 // self.chunk)))
        a, b = self.index(k)[j]
        return json.loads(self.maps[k][a:b].rstrip(b',\r'))

    def __getitem__(self, i):
        j = self.find(i)
        if j is None:
            raise KeyError('no frame at tick %.1f' % (i / 2))
        if j not in self.got:
            while len(self.got) > 7:
                self.got.pop(next(iter(self.got)))
            f = self.raw(j)
            self.got[j] = {**self.base, **f} if 'puppets' in f else f
        return self.got[j]

    def __iter__(self):
        return (self[i] for i in range(self.n))


class Heard(Frames):
    """What the sound needs of the frames (act1_heard_<k>.json): where things are, not how they are posed. Each read once."""

    def __init__(self, tl):
        super().__init__(tl, 'heard')
        self.base = {k: self.base[k] for k in ('night', 'duck', 'bed', 'beds', 'ghost', 'van', 'road', 'mourners') if k in self.base}

    def __getitem__(self, i):
        j = self.find(i)
        if j not in self.got:
            f = self.raw(j)
            self.got[j] = {**self.base, **f} if f.get('show') else f
        return self.got[j]


@functools.lru_cache(4096)
def wide(font, text):
    """How wide a text is (PIL works it out letter by letter, and every line is measured again every frame)."""
    return font.getlength(text)


@functools.lru_cache(256)
def impact(px):
    return ImageFont.truetype('/System/Library/Fonts/Supplemental/Impact.ttf', px)


def load_timeline():
    """The simulator's timeline: act1_timeline.json and its frames in chunks (act1_frames_<k>.json)."""
    tl = json.load(open(TIMELINE))
    if 'frames' not in tl:
        tl['frames'] = Frames(tl)
    return tl


def face_shades(P):
    """How much of the show's own lamps each face of the set takes, by the way it looks."""
    n = np.cross(P[:, 1] - P[:, 0], P[:, 2] - P[:, 0])
    n = np.abs(n / np.maximum(1e-9, np.linalg.norm(n, axis=1, keepdims=True)))
    return n[:, 1] * 0.95 + n[:, 2] * 0.8 + n[:, 0] * 0.6


def lamps(fr):
    """What lights the show in a frame, for R.lights: (the hall, the bar, the stage and its wash; the Wisps' four small lamps; the gags' lamps)."""
    li, wi, ke = fr.get('light') or (), fr.get('wisps') or (), fr.get('keys') or ()
    return np.array(li, float).reshape(-1), np.array(wi, float).reshape(-1, 8), np.array(ke, float).reshape(-1, 7)


def take_look(tl):
    """The client's own look and sound numbers (finale/FinaleLook, exported by the simulator as "look"): the constants above are only
    fallbacks for an old timeline."""
    global GHOST_ALPHA, VAN_TINT, VAN_ALPHA, VOICE, FILM, BLEND, RUMP_BACK, RUMP_UP, ROAD_VOICE, SAID_VOICE
    lk = tl.get('look') or {}
    GHOST_ALPHA = lk.get('ghostAlpha', GHOST_ALPHA)
    if 'vanTint' in lk:
        VAN_TINT, VAN_ALPHA = tuple(lk['vanTint'][:3]), lk['vanTint'][3]
    VOICE, FILM, BLEND = lk.get('voice', VOICE), lk.get('film', FILM), lk.get('blend', BLEND)
    RUMP_BACK, RUMP_UP = lk.get('rumpBack', RUMP_BACK), lk.get('rumpUp', RUMP_UP)
    ROAD_VOICE, SAID_VOICE = lk.get('roadVoice', 0.9), lk.get('saidVoice', 0.9)


ROAD_VOICE = SAID_VOICE = 0.9
MARIACHI = 1.12                # client/MariachiRenderer.SCALE
# every instrument (his trumpet too: it hung in the air, 2026-12-21), and what only the others have or wear (client/MariachiRenderer.preRender)
MARIACHI_HIDDEN = tuple(i + f for i in ('guitar', 'requinto', 'vihuela', 'guitarron', 'violin', 'trumpet', 'maraca', 'hand_mic') for f in ('', '_floor')) + (
    'bow', 'mic_stand', 'shades', 'chair')
TRUMPETER_HIDDEN = tuple(n for n in MARIACHI_HIDDEN if n != 'trumpet')        # (he has his trumpet in the game: it was left out here until 2026-12-25)


def in_van(tl, t):
    return t >= tl['cues']['board']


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


LIGHTS, LEVELS = CANDLES, np.full(len(CANDLES), float(CANDLE_LEVEL))
EMIT = {'lantern': 15, 'campfire': 15, 'glowstone': 15, 'ochre_froglight': 15, 'sea_lantern': 15, 'shroomlight': 15}


def add_lights(blocks):
    """Act II's light blocks (the road's lanterns, the venue's) as light sources, as the game lights them (Manhattan fall-off)."""
    global LIGHTS, LEVELS
    extra = [(x + 0.5, y + 0.5, z + 0.5, EMIT[st.split(':')[1].split('{')[0]]) for x, y, z, st in blocks
             if st.split(':')[1].split('{')[0] in EMIT]
    if extra:
        e = np.array(extra, np.float32)
        LIGHTS = np.concatenate([CANDLES, e[:, :3]])
        LEVELS = np.concatenate([np.full(len(CANDLES), float(CANDLE_LEVEL)), e[:, 3]])


def block_level(p):
    return R.block_level(np.atleast_2d(np.asarray(p, float)), LIGHTS, LEVELS)


def light_rgb(level):
    return np.clip(NIGHT_SKY + WARM * curve(level)[..., None], 0, 1)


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


@functools.lru_cache(8192)
def turned(yaw, pitch, roll, s):
    """Ry Rx Rz S, 4 x 4 (never write into it: it is kept)."""
    return Ry(yaw) @ Rx(pitch) @ Rz(roll) @ S(s)


def placed_at(at, yaw, pitch, roll, s, dy=0.0):
    """T(at) Ry(yaw) Rx(pitch) Rz(roll) S(s)."""
    m = turned(yaw, pitch, roll, s).copy()
    m[:3, 3] = at[0], at[1] + dy, at[2]
    return m


MIR = np.diag([-1.0, 1, 1, 1])
WHITE = np.ones(3)
NO_LAMPS = np.zeros(0), np.zeros((0, 8)), np.zeros((0, 7))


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
    elif name == 'grass_block':
        tx = {'top': 'grass_block_top', 'side': 'grass_block_side', 'bottom': 'dirt'}
    elif name == 'dirt_path':
        tx = {'top': 'dirt_path_top', 'side': 'dirt_path_side', 'bottom': 'dirt'}
        shape = [(0, 0, 0, 1, 15 / 16, 1)]
    elif name.endswith('_slab'):
        base = {'polished_andesite_slab': 'polished_andesite', 'dark_oak_slab': 'dark_oak_planks'}.get(name, name[:-5])
        tx = dict.fromkeys(tx, base)
        shape = [(0, 0, 0, 1, 0.5, 1)]
    elif name == 'oak_log':
        tx = {'top': 'oak_log_top', 'side': 'oak_log', 'bottom': 'oak_log_top'}
    elif name.endswith('_fence'):
        tx = dict.fromkeys(tx, name.replace('_fence', '_planks'))
        shape = [(6 / 16, 0, 6 / 16, 10 / 16, 1, 10 / 16)]
    elif name in ('glowstone', 'shroomlight'):
        glow = True
    elif name == 'ochre_froglight':
        tx = {'top': 'ochre_froglight_top', 'side': 'ochre_froglight_side', 'bottom': 'ochre_froglight_top'}
        glow = True
    elif name == 'smooth_stone':
        tx = {'top': 'smooth_stone', 'side': 'smooth_stone_slab_side', 'bottom': 'smooth_stone'}
    elif name == 'chest':                       # Act IV's piles of chests (the game draws it as an entity: planks stand in)
        tx = dict.fromkeys(tx, 'oak_planks')
        shape = [(1 / 16, 0, 1 / 16, 15 / 16, 14 / 16, 15 / 16)]
    elif name == 'glass':
        mode = 'blend'
    elif name == 'chain':
        shape = [(6.5 / 16, 0, 6.5 / 16, 9.5 / 16, 1, 9.5 / 16)]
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


def face_shade(n):
    return 0.6 * n[0] ** 2 + 0.8 * n[2] ** 2 + (1.0 if n[1] > 0 else 0.5) * n[1] ** 2


def set_polys(blocks, atlas):
    """The set's faces as arrays (P, UV, tid, rgb per corner), the solid ones and the glass apart, in the blocks' own order; with them the
    walls the solid blocks make (merged into large rectangles, R.walls)."""
    at = {(x, y, z): st for x, y, z, st in blocks}
    cells = np.array(list(at), np.int64).reshape(-1, 3)
    states = {}
    for i, st in enumerate(at.values()):
        states.setdefault(st, []).append(i)
    looks = {st: block_look(st) for st in states}
    lo0 = cells.min(0) - 3
    full = np.zeros(cells.max(0) - lo0 + 4, bool)

    def clear(name):
        return Tex.block(name)[..., 3].min() <= 0.1
    for st, ix in states.items():
        sh, _, mode, _ = looks[st]
        if sh == [FULL] and mode == 'opaque':
            full[tuple((cells[ix] - lo0).T)] = True
    got = {'opaque': [], 'blend': []}
    for st, ix in states.items():
        shape, tx, mode, glow = looks[st]
        ix = np.array(ix)
        for bi, box in enumerate(shape):
            lo, hi = np.array(box[:3]), np.array(box[3:])
            for fi, (fname, (corners, n)) in enumerate(FACES.items()):
                use = ix
                if box == FULL:
                    use = ix[~full[tuple((cells[ix] + NEIGHBOUR[fname] - lo0).T)]]
                if not len(use):
                    continue
                local = np.array([[(hi if c[i] else lo)[i] for i in range(3)] for c in corners], float)
                pts = local[None] + cells[use][:, None, :]
                key = 'top' if fname == 'up' else 'bottom' if fname == 'down' else 'side'
                if 'front' in tx and fname == tx.get('facing'):
                    key = 'front'
                # texture coords from the face's own extent in the block (so slabs and panels show the right part)
                ax = {'up': (0, 2), 'down': (0, 2), 'north': (0, 1), 'south': (0, 1), 'west': (2, 1), 'east': (2, 1)}[fname]
                uv = np.stack([local[:, ax[0]] * 16, (1 - local[:, ax[1]]) * 16 if ax[1] == 1 else local[:, ax[1]] * 16], -1)
                if fname in ('north', 'east'):
                    uv[:, 0] = 16 - uv[:, 0]
                if glow:
                    rgb = np.ones((len(use), 4, 3))
                else:
                    rgb = light_rgb(block_level((pts + np.array(n) * 0.5).reshape(-1, 3)).reshape(-1, 4)) * face_shade(np.array(n, float))
                    if box == FULL:
                        # vanilla's corner shade: the cells meeting at each corner in front of the face, each solid one darkens it (1 -> 0.2, averaged)
                        front, axes = cells[use] + n - lo0, [i for i in range(3) if n[i] == 0]
                        for k, c in enumerate(corners):
                            a, b = np.zeros(3, int), np.zeros(3, int)
                            a[axes[0]], b[axes[1]] = 1 if c[axes[0]] else -1, 1 if c[axes[1]] else -1
                            s1, s2 = full[tuple((front + a).T)], full[tuple((front + b).T)]
                            s3 = full[tuple((front + a + b).T)] | (s1 & s2)
                            rgb[:, k] *= ((1 + ((0 + np.where(s1, 0.2, 1.0)) + np.where(s2, 0.2, 1.0) + np.where(s3, 0.2, 1.0))) / 4)[:, None]
                if tx[key] in ('grass_block_top', 'oak_leaves'):
                    rgb = rgb * GRASS_TINT
                tid = atlas.add('block/' + tx[key], Tex.block(tx[key]))
                wall = box == FULL and mode == 'opaque' and not clear(tx[key])
                got[mode].append((use * 64 + bi * 8 + fi, pts, np.broadcast_to(uv, (len(use), 4, 2)), np.full(len(use), tid, np.int64), rgb,
                                  np.full(len(use), fi if wall else -1), cells[use]))
    out = {}
    for k, parts in got.items():
        if not parts:
            out[k] = (np.zeros((0, 4, 3)), np.zeros((0, 4, 2)), np.zeros(0, np.int64), np.zeros((0, 4, 3)))
            continue
        o = np.argsort(np.concatenate([q[0] for q in parts]), kind='stable')
        P, UV, tid, rgb, wall, cell = (np.concatenate([q[i] for q in parts])[o] for i in range(1, 7))
        out[k] = (np.ascontiguousarray(P), np.ascontiguousarray(UV), tid, np.ascontiguousarray(rgb))
        if k == 'opaque':
            out['walls'] = wall_rects(wall, cell)
    return out


def wall_rects(kind, cell):
    """The solid blocks' faces, side by side in one plane, as few large rectangles as come easily: (n, 4, 3) corners as FACES lists them."""
    out, order = [], list(FACES.values())
    for fi, (corners, n) in enumerate(order):
        ax = next(i for i in range(3) if n[i])
        u, v = [i for i in range(3) if i != ax]
        planes = {}
        for c in cell[kind == fi].tolist():
            planes.setdefault(c[ax], set()).add((c[u], c[v]))
        for d, left in planes.items():
            for a, b in sorted(left):
                if (a, b) not in left:
                    continue
                w = h = 1
                while (a + w, b) in left:
                    w += 1
                while all((a + i, b + h) in left for i in range(w)):
                    h += 1
                left.difference_update((a + i, b + j) for i in range(w) for j in range(h))
                lo, hi = [0] * 3, [0] * 3
                lo[ax], lo[u], lo[v] = d, a, b
                hi[ax], hi[u], hi[v] = d + 1, a + w, b + h
                out.append([[(hi if c[i] else lo)[i] for i in range(3)] for c in corners])
    return np.array(out, float).reshape(-1, 4, 3)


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


class Channel:
    """One keyed channel, its times sorted once (anim_preview.channel's sums)."""

    def __init__(self, keys):
        ks = sorted((float(k), v) for k, v in keys.items())
        self.t = [k for k, _ in ks]
        self.v = [np.array(v['vector'], float) for _, v in ks]
        self.k = [v for _, v in ks]

    def at(self, t):
        ts, vs = self.t, self.v
        if t <= ts[0]:
            return vs[0]
        if t >= ts[-1]:
            return vs[-1]
        i = bisect_right(ts, t) - 1
        u = (t - ts[i]) / max(ts[i + 1] - ts[i], 1e-9)
        va, vb, b = vs[i], vs[i + 1], self.k[i + 1]
        if b.get('lerp_mode') == 'catmullrom':
            p0 = vs[i - 1] if i > 0 else va
            p3 = vs[i + 2] if i + 2 < len(vs) else vb
            return 0.5 * (2 * va + (-p0 + vb) * u + (2 * p0 - 5 * va + 4 * vb - p3) * u * u + (-p0 + 3 * va - 3 * vb + p3) * u ** 3)
        return va + (vb - va) * AP.ease(b.get('easing'), u, (b.get('easingArgs') or [None])[0])


class Rig:
    def __init__(self, geo, tex, anims, atlas):
        g = json.load(open(os.path.join(ASSETS, 'geo/entity/%s.geo.json' % geo)))['minecraft:geometry'][0]
        bones, names = {b['name']: b for b in g['bones']}, []

        def visit(n):                        # parents before children
            if n not in names:
                if bones[n].get('parent'):
                    visit(bones[n]['parent'])
                names.append(n)
        for b in g['bones']:
            visit(b['name'])
        self.names, self.index = names, {n: i for i, n in enumerate(names)}
        self.parent = np.array([self.index[bones[n]['parent']] if bones[n].get('parent') else -1 for n in names], np.int64)
        self.pivot = np.array([bones[n]['pivot'] for n in names], float)
        self.rest = np.array([bones[n].get('rotation', [0, 0, 0]) for n in names], float)
        tx = Tex.papon('textures/entity/%s.png' % tex)
        self.tid = atlas.add(tex, tx)
        scale = np.array([tx.shape[1] / g['description']['texture_width'], tx.shape[0] / g['description']['texture_height']])
        P0, UV, bone = [], [], []
        # faces in the rig's own order (how a see-through actor overlaps itself)
        for b in g['bones']:
            for c in b.get('cubes', []):
                for p, uv in cube_faces(c):
                    P0.append(p)
                    UV.append(uv * scale)
                    bone.append(self.index[b['name']])
        mesh = os.path.join(ASSETS, 'meshes/%s.json' % geo)
        if not P0 and os.path.exists(mesh):
            # a rig with no cubes is drawn by its mesh (the van since 2026-12-18: tools/gen_caravan.py), skinned to one bone a vertex
            m = json.load(open(mesh))
            pos = np.array(m['positions'], float).reshape(-1, 3)
            uv = np.array(m['uvs'], float).reshape(-1, 2)
            uv[:, 1] = 1 - uv[:, 1]
            idx = np.array(m['indices'], np.int64).reshape(-1, 4)
            mb = np.array([self.index[n] for n in m['bones']], np.int64)[np.array(m['joints'], np.int64)[0::2]]
            P0, UV, bone = list(pos[idx]), list((uv * [tx.shape[1], tx.shape[0]])[idx]), list(mb[idx[:, 0]])
        self.P0, self.UV, self.bone = np.array(P0), np.array(UV), np.array(bone, np.int64)
        self.reach = 1.5 * float(np.sqrt((self.P0.reshape(-1, 3) ** 2).sum(1).max())) / 16       # with its doors open and to spare
        self.anims = json.load(open(os.path.join(ASSETS, 'animations/entity/%s.animation.json' % anims)))['animations']
        self.prefix, self.clips = 'animation.%s.' % anims, {}

    def channels(self, clip):
        if clip not in self.clips:
            a = self.anims.get(self.prefix + clip)
            if a is None and clip:
                print('  (no clip %s%s)' % (self.prefix, clip))
            a = a or {'bones': {}}
            chans = [(self.index[n], k, Channel(ch[key])) for n, ch in a['bones'].items() if n in self.index
                     for k, key in enumerate(('rotation', 'position', 'scale')) if key in ch]
            self.clips[clip] = a.get('animation_length', 0), a.get('loop') is True, chans
        return self.clips[clip]

    def local(self, clip, secs):
        """Keyed rotation, position, scale (3 x bones x 3) of a clip at a time."""
        length, loop, chans = self.channels(clip)
        out = np.zeros((3, len(self.names), 3))
        out[2] = 1
        t = secs % length if loop and length else secs
        for i, k, ch in chans:
            out[k, i] = ch.at(t)
        out[1, :, 0] *= -1                       # GeckoLib moves a bone by its keyed x along the rig's own +x; R.hierarchy mirrors it (2026-12-22: it went the other way here than in the game)
        return out

    def pose(self, clip, secs, hidden=(), face=None, before=None, blend=1.0, act=None):
        """Bone matrices (geo px) and whether each is drawn. {@code before}: the pose (clip, secs) it blends from, GeckoLib's way.
        {@code face}: bone -> the nine channels OfrendaFace set, which replace the clip's, as client/FinaleFace does."""
        L = self.local(clip, secs)
        if before and blend < 1:
            L = self.local(*before) * (1 - blend) + L * blend
        for n, f in (face or {}).items():
            if n in self.index:
                L[:, self.index[n]] = np.array(f, float).reshape(3, 3)
        for n, r in (act or {}).items():          # finale/Acting: added to the clip's rotation (client/FinaleFace)
            if n in self.index:
                L[0, self.index[n]] += np.array(r, float)
        hide = np.zeros(len(self.names), bool)
        for n in hidden:
            if n in self.index:
                hide[self.index[n]] = True
        return R.hierarchy(self.parent, self.pivot, L[0] + self.rest, L[1], L[2], hide)

    def pose_game(self, ch, hid, names, hidden=()):
        """Bone matrices from GeckoLib's own bone values (Poses.get): its rotation (radians, rest included; X and Y mirrored) and offset
        (X mirrored) back into the rig's terms."""
        Rr, P, Sc = np.zeros((len(self.names), 3)), np.zeros((len(self.names), 3)), np.ones((len(self.names), 3))
        Rr[:] = self.rest
        hide = np.zeros(len(self.names), bool)
        for j, n in enumerate(names):
            i = self.index.get(n)
            if i is None:
                continue
            c = ch[j]
            Rr[i] = np.degrees([-c[0], -c[1], c[2]])
            P[i] = (-c[3], c[4], c[5])
            Sc[i] = c[6:9]
            hide[i] = hid[j]
        for n in hidden:
            if n in self.index:
                hide[self.index[n]] = True
        return R.hierarchy(self.parent, self.pivot, Rr, P, Sc, hide)

    def world(self, entity, M, vis):
        """(P, UV, shade) of the posed rig's faces; entity = T(at) Ry(180-yaw) S(scale)."""
        P, idx, shade = R.skin(entity @ S(1 / 16), M, vis, self.P0, self.bone, -1.0)
        return P, self.UV[idx], shade

    def bone_game(self, M, name):
        """The bone's matrix in GeckoLib's model space (x mirrored), px."""
        return MIR @ M[self.index[name]] @ MIR

    def pivot_game(self, name):
        p = self.pivot[self.index[name]]
        return (-p[0], p[1], p[2])


class Poses:
    """The actors as GeckoLib itself posed them (the simulator's act1_poses: the engine's GeoSim/PoseTrack, the game's own clip driver,
    faces and acting), so the animatic's limbs are the game's. Absent (an old run, --no-poses): the clips are evaluated here instead."""

    def __init__(self, out=OUT, prefix='act1'):
        j = json.load(open(os.path.join(out, prefix + '_poses.json')))
        self.bin = np.memmap(os.path.join(out, prefix + '_poses.bin'), np.uint8, 'r')
        self.rigs, self.actors = j['rigs'], [(a['id'], a['rig']) for a in j['actors']]
        self.frames = {round(f[0] * 2): (f[1], f[2]) for f in j['frames']}

    def get(self, t, who):
        """(rot (rad), pos (px), scale, hidden) per bone in GeckoLib's terms and the rig's bone names, or None."""
        f = self.frames.get(round(t * 2))
        if not f:
            return None
        off, n = f
        for _ in range(n):
            k = int(self.bin[off]) | int(self.bin[off + 1]) << 8
            rig = self.actors[k][1]
            nb = len(self.rigs[rig])
            size = 4 + nb * 19
            if self.actors[k][0] == who:
                ch = np.frombuffer(self.bin[off + 4:off + 4 + nb * 18].tobytes(), '<f2').astype(float).reshape(nb, 9)
                hid = np.asarray(self.bin[off + 4 + nb * 18:off + size]) > 0
                return ch, hid, self.rigs[rig]
            off += size
        return None


    def raw(self, t):
        """Everything of a moment's poses, as kept."""
        if not hasattr(self, 'ends'):
            offs = sorted(o for o, _ in self.frames.values()) + [len(self.bin)]
            self.ends = dict(zip(offs, offs[1:]))
        off = self.frames.get(round(t * 2), (None,))[0]
        return b'' if off is None else self.bin[off:self.ends[off]].tobytes()


def load_poses():
    try:
        return Poses()
    except (OSError, ValueError, KeyError):
        return None


# ---------------------------------------------------------------- the altar's props (meshes/finale_*.json)


class Mesh:
    def __init__(self, name, atlas, skins=(), file=None):
        m = json.load(open(os.path.join(ASSETS, file or 'meshes/finale_%s.json' % name)))
        pos = np.array(m['positions'], float).reshape(-1, 3) / 16
        pos[:, 0] *= -1
        uv = np.array(m['uvs'], float).reshape(-1, 2)
        uv[:, 1] = 1 - uv[:, 1]
        path = m['texture'].split(':')[1]
        tex = Tex.papon(path)
        self.tid = {'': atlas.add(path, tex)}
        for k in skins:                       # the photo's other faces (tools/gen_finale_props.py)
            p = path.replace('.png', '_%s.png' % k)
            if os.path.exists(os.path.join(ASSETS, p)):
                self.tid[k] = atlas.add(p, Tex.papon(p))
        idx = np.array(m['indices'], int).reshape(-1, 4)
        self.P, self.UV = pos[idx], (uv * [tex.shape[1], tex.shape[0]])[idx]
        a, n = m.get('groups', {}).get('glow', [0, 0])
        self.glow = np.array([a <= i * 4 < a + n for i in range(len(idx))], bool)
        self.box = R.box_of(self.P)


# the game's own things among the props (finale/Vanilla: "item:NS:PATH", "block:NS:PATH[k=v]", "chest:OPEN"), out of the vanilla jar and the pack's (read only)
MODS = os.environ.get('PAPON_MODS', os.path.expanduser('~/Documents/curseforge/minecraft/Instances/Groid Pack OG/mods'))


class Real:
    """One of them as quads like a Mesh's: P (blocks), UV (texels), tex (a texture id a quad); an item whose picture moves has one set a tick (frames)."""
    jars = {}

    @classmethod
    def read(cls, ns, path):
        """A file of a mod's assets, or None: the vanilla jar, else the jar in the pack's mods (or libs/) that has the namespace in its name."""
        if ns not in cls.jars:
            names = [j for j in MC_JARS if j and os.path.exists(j)][:1] if ns == 'minecraft' else \
                    [j for d in (MODS, os.path.join(ROOT, 'libs')) for j in sorted(glob.glob(os.path.join(d, '*.jar'))) if ns in re.sub('[^a-z]', '', os.path.basename(j).lower())]
            cls.jars[ns] = [zipfile.ZipFile(j) for j in names]
        for z in cls.jars[ns]:
            try:
                return z.read('assets/%s/%s' % (ns, path))
            except KeyError:
                pass
        return None

    @classmethod
    def model(cls, ref):
        """A model with its parents' elements and textures."""
        ns, path = ref.split(':') if ':' in ref else ('minecraft', ref)
        raw = cls.read(ns, 'models/%s.json' % path)
        if raw is None:
            return {'textures': {}, 'elements': []}
        m = json.loads(raw)
        up = cls.model(m['parent']) if 'parent' in m and not m['parent'].startswith('builtin') else {'textures': {}, 'elements': []}
        return {'textures': {**up['textures'], **m.get('textures', {})}, 'elements': m.get('elements') or up['elements']}

    def __init__(self, name, atlas):
        self.glow, self.solid = name == TEMPEST, True
        kind, rest = name.split(':', 1)
        self.frames = {'item': self.item, 'block': self.block, 'chest': self.chest}[kind](rest, atlas)
        self.box = R.box_of(np.concatenate([f[0] for f in self.frames]))

    @staticmethod
    def picture(ref):
        ns, path = ref.split(':') if ':' in ref else ('minecraft', ref)
        raw = Real.read(ns, 'textures/%s.png' % path)
        if raw is None:
            return None, None
        im = np.asarray(Image.open(BytesIO(raw)).convert('RGBA'), np.float32) / 255
        meta = Real.read(ns, 'textures/%s.png.mcmeta' % path)
        return im, json.loads(meta).get('animation', {}) if meta else {}

    def item(self, rest, atlas):
        """A flat item as the game makes it: its picture front and back, a texel's thickness between them."""
        ns, path = rest.split(':')
        ref = self.model('%s:item/%s' % (ns, path))['textures'].get('layer0')
        im, meta = self.picture(ref) if ref else (None, None)
        if im is None:
            m = Mesh('chakram', atlas)            # the mod is not there: ours (FinaleProps does the same)
            self.glow = False
            return [(m.P, m.UV, np.full(len(m.P), m.tid['']))]
        w = im.shape[1]
        order = [f if isinstance(f, int) else f['index'] for f in meta.get('frames', range(im.shape[0] // w))]
        frames = []
        for f in order:
            tex = im[f * w:f * w + w]
            tid, on, P, UV = atlas.add('real/%s/%d' % (ref, f), tex), np.pad(tex[..., 3] > 0.05, 1), [], []
            a, d = 0.5, 0.5 / 16
            for z, x0, x1 in ((d, -a, a), (-d, a, -a)):
                u = (0, w) if z > 0 else (w, 0)
                P.append([(x0, -a, z), (x1, -a, z), (x1, a, z), (x0, a, z)])
                UV.append([(u[0], w), (u[1], w), (u[1], 0), (u[0], 0)])
            for y in range(w):
                for x in range(w):
                    if not on[y + 1, x + 1]:
                        continue
                    X0, X1, Y1, Y0 = x / w - a, (x + 1) / w - a, a - y / w, a - (y + 1) / w
                    for dx, dy, q in ((0, -1, [(X0, Y1, d), (X1, Y1, d), (X1, Y1, -d), (X0, Y1, -d)]), (0, 1, [(X0, Y0, -d), (X1, Y0, -d), (X1, Y0, d), (X0, Y0, d)]),
                                      (-1, 0, [(X0, Y0, -d), (X0, Y0, d), (X0, Y1, d), (X0, Y1, -d)]), (1, 0, [(X1, Y0, d), (X1, Y0, -d), (X1, Y1, -d), (X1, Y1, d)])):
                        if not on[y + 1 + dy, x + 1 + dx]:
                            P.append(q)
                            UV.append([(x + 0.1, y + 0.1), (x + 0.9, y + 0.1), (x + 0.9, y + 0.9), (x + 0.1, y + 0.9)])
            frames += [(np.array(P), np.array(UV), np.full(len(P), tid))] * int(meta.get('frametime', 1) if meta else 1)
        return frames

    def block(self, rest, atlas):
        ident, _, st = rest.partition('[')
        ns, path = ident.split(':')
        want = dict(kv.split('=') for kv in st.rstrip(']').split(',')) if st else {}
        vs = json.loads(self.read(ns, 'blockstates/%s.json' % path))['variants']
        v = next((v for k, v in vs.items() if all(want.get(a.split('=')[0], 'false') == a.split('=')[1] for a in k.split(',') if a)), next(iter(vs.values())))
        m = self.model((v[0] if isinstance(v, list) else v)['model'])
        P, UV, T_ = [], [], []
        for e in m['elements']:
            lo, hi = np.array(e['from'], float), np.array(e['to'], float)
            Q, _ = box_quads(lo, hi)
            for (face, (corners, n)), q in zip(FACES.items(), Q):
                fc = e['faces'].get(face)
                if not fc:
                    continue
                tex = fc['texture']
                while tex.startswith('#'):
                    tex = m['textures'][tex[1:]]
                im, _m = self.picture(tex)
                w = im.shape[1]
                x, y, z = q[:, 0], q[:, 1], q[:, 2]
                # the texture across the face as the game lays it (seen from outside)
                full = {'up': (x, z), 'down': (x, 16 - z), 'north': (16 - x, 16 - y), 'south': (x, 16 - y), 'west': (z, 16 - y), 'east': (16 - z, 16 - y)}[face]
                uv = np.stack(full, 1)
                if 'uv' in fc:
                    a, b = uv.min(0), uv.max(0)
                    u = np.array(fc['uv'], float)
                    uv = u[:2] + (uv - a) / np.where(b > a, b - a, 1) * (u[2:] - u[:2])
                if 'rotation' in e:
                    r = e['rotation']
                    q = (q - r['origin']) @ {'x': Rx, 'y': Ry, 'z': Rz}[r['axis']](r['angle'])[:3, :3].T + r['origin']
                P.append((q - [8, 0, 8]) / 16)
                UV.append(uv * w / 16)
                T_.append(atlas.add('real/' + tex, im[:w]))
        return [(np.array(P), np.array(UV), np.array(T_))]

    def chest(self, rest, atlas):
        """The vanilla chest (ChestRenderer.createSingleBodyLayer): the box, the lid and the lock on it hinged at the back, up by OPEN as it eases it."""
        im, _ = self.picture('entity/chest/normal')
        tid = atlas.add('real/chest', im)
        up = -(1 - (1 - float(rest)) ** 3) * 90
        P, UV = [], []
        for lo, size, (u, v), lid in (((1, 0, 1), (14, 10, 14), (0, 19), False), ((1, 0, 0), (14, 5, 14), (0, 0), True), ((7, -2, 14), (2, 4, 1), (0, 0), True)):
            w, h, d = size
            Q, _n = box_quads(np.array(lo, float), np.array(lo, float) + size)
            for (face, _c), q in zip(FACES.items(), Q):
                # ModelPart's unfolding: its "down" face is the lower y (drawn here the right way up), its "north" the lower z
                x, y, z = q[:, 0] - lo[0], q[:, 1] - lo[1], q[:, 2] - lo[2]
                uv = {'down': (u + d + x, v + d - z), 'up': (u + d + w + x, v + d - z), 'west': (u + d - z, v + d + y), 'north': (u + d + x, v + d + y),
                      'east': (u + d + w + z, v + d + y), 'south': (u + d + w + d + w - x, v + d + y)}[face]
                if lid:
                    q = (q @ Rx(up)[:3, :3].T) + [0, 9, 1]
                P.append((q - [8, 0, 8]) / 16)
                UV.append(np.stack(uv, 1))
        return [(np.array(P), np.array(UV), np.full(len(P), tid))]


TEMPEST = 'item:simplyswords:tempest'         # finale/Vanilla.TEMPEST


# ---------------------------------------------------------------- the scene


class Canvas:
    """The frame being drawn: its camera and its colour and depth."""

    def __init__(self, W, H, eye, aim, fov, roll, atlas):
        self.W, self.H, self.atlas = W, H, atlas
        self.eye = np.array(eye, float)
        f = np.array(aim, float) - self.eye
        f /= np.linalg.norm(f)
        r = np.cross(f, [0, 1, 0])
        r = np.array([1.0, 0, 0]) if np.linalg.norm(r) < 1e-6 else r / np.linalg.norm(r)
        u = np.cross(r, f)
        if roll:
            a = math.radians(roll)
            r, u = r * math.cos(a) + u * math.sin(a), -r * math.sin(a) + u * math.cos(a)
        self.f, self.r, self.u = f, r, u
        self.focal = (H / 2) / math.tan(math.radians(fov) / 2)
        self.color = np.zeros((H, W, 3), np.float32)
        self.depth = np.full((H, W), 1e9, np.float32)
        self.cam = np.concatenate([self.eye, r, u, f, [self.focal]])
        self.wall = np.zeros(((H + R.TILE - 1) // R.TILE, (W + R.TILE - 1) // R.TILE), np.float32)      # nothing hides anything yet

    def sees(self, at, r):
        """Whether any of a ball round `at` can be in the picture."""
        d = np.asarray(at, float) - self.eye
        z = d @ self.f
        if z < -r:
            return False
        tx, ty = self.W / 2 / self.focal, self.H / 2 / self.focal
        return abs(d @ self.r) - tx * z <= r * math.hypot(1, tx) and abs(d @ self.u) - ty * z <= r * math.hypot(1, ty)

    def unseen(self, box, A=None):
        """Whether nothing in a box (lo, hi: 6 numbers, placed by A) can be in the picture: outside it, or behind the set's walls."""
        return R.unseen(box if A is None else R.placed_box(box, A), self.cam, self.wall, self.W, self.H)

    def quads(self, P, UV, tid, rgb, mode=R.OPAQUE, alpha=1.0):
        n = len(P)
        if not n or n > 64 and R.unseen(R.box_of(P), self.cam, self.wall, self.W, self.H):
            return
        tid = np.full(n, tid, np.int64) if np.ndim(tid) == 0 else tid
        rgb = np.ascontiguousarray(np.broadcast_to(rgb if np.ndim(rgb) == 3 else np.asarray(rgb)[..., None, :], (n, 4, 3)), float)
        alpha = np.ascontiguousarray(np.broadcast_to(alpha, (n, 4)), float)
        R.quads(np.ascontiguousarray(P, float), np.ascontiguousarray(UV, float), tid, rgb, np.full(n, mode, np.int64) if np.ndim(mode) == 0 else mode, alpha,
                self.atlas.data, self.atlas.table, self.eye, self.r, self.u, self.f, self.focal, self.color, self.depth)


# ---------------------------------------------------------------- Act II: the road set and its stand-ins (flat colours, moonlit)

PIECE_RGB = {'dirt': (0.36, 0.25, 0.17), 'grass_block': (0.30, 0.48, 0.22), 'dirt_path': (0.55, 0.45, 0.28), 'polished_andesite': (0.58, 0.58, 0.56),
             'polished_andesite_slab': (0.58, 0.58, 0.56), 'smooth_stone': (0.62, 0.62, 0.62), 'oak_log': (0.40, 0.31, 0.19),
             'oak_leaves': (0.20, 0.42, 0.16), 'polished_blackstone_bricks': (0.22, 0.20, 0.24), 'smooth_quartz': (0.90, 0.88, 0.84),
             'dark_oak_slab': (0.30, 0.20, 0.12)}
MOON = 0.55                                   # how much the moon lights the road set (the animatic's night is darker than the game's)


def box_quads(lo, hi):
    """A box's six faces: (6, 4, 3) corners, (6, 3) normals."""
    P, N = [], []
    for fname, (corners, n) in FACES.items():
        P.append([[(hi if c[i] else lo)[i] for i in range(3)] for c in corners])
        N.append(n)
    return np.array(P, float), np.array(N, float)


ROAD_X = 13.5


def road_blocks(pieces):
    """Act II's set as blocks for set_polys: of the ground only its top (and only near the road: farther off, the backdrop's
    plain), everything else whole."""
    out = {}
    for x0, y0, z0, x1, y1, z1, b in pieces:
        if '[' in b:                            # a state, the game's way (id[k=v,...]) into the simulator's (id{k=v, ...})
            b = b[:b.index('[')] + '{' + ', '.join(b[b.index('[') + 1:-1].split(',')) + '}'
        name = b.split('{')[0].split(':')[1]
        if name == 'dirt':
            continue
        ground = name in ('grass_block', 'dirt_path', 'polished_andesite', 'polished_andesite_slab', 'smooth_stone')
        xa, xb = (max(x0, int(ROAD_X) - 40), min(x1, int(ROAD_X) + 40)) if ground else (x0, x1)
        ya = y1 if ground else y0
        for x in range(xa, xb + 1):
            for y in range(ya, y1 + 1):
                for z in range(z0, z1 + 1):
                    out[(x, y, z)] = b
    return [(x, y, z, b) for (x, y, z), b in out.items()]


def road_polys(pieces):
    P, rgb = [], []
    for x0, y0, z0, x1, y1, z1, b in pieces:
        name = b.split(':')[1]
        top = y1 + (0.5 if name.endswith('_slab') else 1)
        q, n = box_quads((x0, y0, z0), (x1 + 1, top, z1 + 1))
        keep = n[:, 1] >= 0 if y0 <= 64 else np.ones(6, bool)      # nobody sees under the ground
        c = np.array(PIECE_RGB.get(name, (0.5, 0.5, 0.5))) * MOON
        for qq, nn in zip(q[keep], n[keep]):
            P.append(qq)
            rgb.append(np.tile(c * face_shade(nn), (4, 1)))
    return (np.array(P, float).reshape(-1, 4, 3), np.array(rgb, float).reshape(-1, 4, 3)) if P else (np.zeros((0, 4, 3)), np.zeros((0, 4, 3)))


def shade_of(P):
    """Minecraft's face shade for each quad (n,4,3) from its normal (its two diagonals: either winding)."""
    n = np.cross(P[:, 2] - P[:, 0], P[:, 3] - P[:, 1])
    n = n / (np.linalg.norm(n, axis=1, keepdims=True) + 1e-9)
    return 0.62 * n[:, 0] ** 2 + 0.8 * n[:, 2] ** 2 + 0.92 * n[:, 1] ** 2


def oriented(at, yaw, roll, boxes):
    """Boxes (lo, hi, rgb) in an actor's space (x to its left, z forward, y up), turned to yaw and over on its side by roll."""
    E = T(*at) @ Ry(-yaw) @ Rz(roll)
    out = []
    for lo, hi, c in boxes:
        q, n = box_quads(lo, hi)
        w = q.reshape(-1, 3) @ E[:3, :3].T + E[:3, 3]
        nw = n @ E[:3, :3].T
        for k in range(6):
            out.append((w.reshape(6, 4, 3)[k], np.array(c) * face_shade(nw[k])))
    return out


PIG = [((-0.32, 0.3, -0.5), (0.32, 0.85, 0.5), (0.94, 0.62, 0.62)), ((-0.26, 0.45, 0.5), (0.26, 0.95, 0.95), (0.94, 0.62, 0.62)),
       ((-0.12, 0.55, 0.95), (0.12, 0.72, 1.02), (0.85, 0.45, 0.5))] + \
      [((sx - 0.1, 0, sz - 0.1), (sx + 0.1, 0.3, sz + 0.1), (0.85, 0.55, 0.55)) for sx in (-0.2, 0.2) for sz in (-0.35, 0.35)]
JOCKEY = [((-0.2, 0.25, -0.3), (0.2, 0.7, 0.3), (0.95, 0.95, 0.92)), ((-0.12, 0.55, 0.25), (0.12, 0.95, 0.45), (0.95, 0.95, 0.92)),
          ((-0.05, 0.6, 0.45), (0.05, 0.68, 0.56), (0.95, 0.65, 0.1)), ((-0.02, 0, -0.02), (0.02, 0.25, 0.02), (0.95, 0.65, 0.1)),
          ((-0.15, 0.7, -0.1), (0.15, 1.05, 0.12), (0.25, 0.55, 0.65)), ((-0.15, 1.05, -0.12), (0.15, 1.38, 0.18), (0.35, 0.6, 0.3))]
BONE = (0.92, 0.9, 0.82)


def cached_set(blocks, atlas):
    """set_polys, kept in build/finale/cache while the set, what makes it of its blocks and the game's textures are the same."""
    h = hashlib.sha1(json.dumps([blocks, LIGHTS.tolist(), LEVELS.tolist(), NIGHT_SKY.tolist(), WARM.tolist(), next(j for j in MC_JARS if j and os.path.exists(j))]).encode())
    for f in (block_look, set_polys, wall_rects, face_shade, light_rgb, curve, _rgba, cached_set):
        h.update(inspect.getsource(f).encode())
    f = os.path.join(OUT, 'cache', 'set_%s.pickle' % h.hexdigest()[:16])
    if os.path.exists(f):
        got, texs = pickle.load(open(f, 'rb'))
        ids = np.array([atlas.add(k, t) for k, t in texs], np.int64)
    else:
        own = R.Atlas()
        got, texs = set_polys(blocks, own), None
        texs = [(k, own.parts[i].reshape(own.info[i][2], own.info[i][1], 4)) for k, i in own.ids.items()]
        os.makedirs(os.path.dirname(f), exist_ok=True)
        for old in glob.glob(os.path.join(os.path.dirname(f), 'set_*.pickle')):
            os.remove(old)
        tmp = '%s.%d' % (f, os.getpid())
        pickle.dump((got, texs), open(tmp, 'wb'), protocol=4)
        os.replace(tmp, f)
        ids = np.array([atlas.add(k, t) for k, t in texs], np.int64)
    for k in ('opaque', 'blend'):
        P, UV, tid, rgb = got[k]
        got[k] = P, UV, ids[tid] if len(tid) else tid, rgb
    return got


class Scene:
    def __init__(self, tl, W, H, aa=1, clean=False):
        self.tl, self.W, self.H, self.aa, self.clean = tl, W, H, aa, clean
        self.atlas = a = R.Atlas()
        self.white = a.add('white', np.ones((1, 1, 4), np.float32))
        self.ground = [a.add('block/' + n, Tex.block(n)) for n in ('grass_block_top', 'dirt_path_top', 'coarse_dirt')]
        road = road_blocks(tl.get('pieces', []))
        add_lights(road)
        self.set = cached_set(list(tl['set']) + road, a)
        self.road = (np.zeros((0, 4, 3)), np.zeros((0, 4, 3)))
        self.pig_model = MOBS.pig()
        self.pig_tex = a.add('mob/pig', Tex.vanilla('assets/minecraft/textures/entity/pig/pig.png'))
        pg = Tex.vanilla('assets/minecraft/textures/entity/pig/pig.png').copy()
        lum = pg[..., :3] @ np.array([0.3, 0.55, 0.15])
        lum = np.clip((lum - 0.55) * 2.2 + 0.62, 0, 1)                   # its eyes and snout kept: the contrast pulled up
        pg[..., :3] = np.clip(lum[..., None] * np.array([0.6, 0.86, 1.2]) + 0.06, 0, 1)   # his ghost's blue (FinaleActorRenderer)
        self.pig_ghost_tex = a.add('mob/pig_ghost', pg)
        self.chicken_tex = a.add('mob/chicken', Tex.vanilla('assets/minecraft/textures/entity/chicken.png'))
        self.zombie_tex = a.add('mob/zombie', Tex.vanilla('assets/minecraft/textures/entity/zombie/zombie.png'))
        self.chop_tex = a.add('item/porkchop', Tex.vanilla('assets/minecraft/textures/item/porkchop.png'))
        self.ghost = Rig('finale_ghost', 'finale_ghost', 'papon_finale', a)
        self.mourner = Rig('finale_mourner', 'finale_mourner', 'papon_mourner', a)
        self.mariachi = Rig('mariachi', 'mariachi', 'mariachi', a)
        self.van = Rig('caravan', 'caravan', 'caravan', a)
        self.van_glow = a.add('van_glow', Tex.papon('textures/entity/caravan_lamps.png'))
        self.meshes = {n: Mesh(n, a) for n in ('altar', 'toque', 'mustache', 'plate', 'flower', 'ticket', 'flag', 'hanky')}
        self.meshes['frame'] = Mesh('frame', a, tl.get('photos', ()))
        self.meshes['altar'] = Mesh('altar', a, ('blue',))
        # Act III: every prop the timeline names (finale/Rope.props), the Skyline, the vanilla mobs in the line
        for n in tl.get('propMeshes') or sorted({p['mesh'] for fr in tl['frames'] for p in fr.get('props', ())}):
            self.meshes.setdefault(n, Real(n, a) if ':' in n else Mesh(n, a))
        for k in range(101 if any(n.startswith('chest:') for n in self.meshes) else 0):      # (a lid on its way: every step finale/Vanilla.chest writes)
            self.meshes.setdefault('chest:%.2f' % (k / 100), Real('chest:%.2f' % (k / 100), a))
        if tl.get('skyline'):
            self.meshes['skyline'] = Mesh('skyline', a, file='meshes/skyline.json')
        # the pictures OfrendaFx.stroke draws, out of the mod they are of
        self.pictures = {}
        for n in ['entities/slash'] + ['particle/slash_%d' % i for i in range(1, 7)] + ['particle/charge_%d' % i for i in (1, 2, 3)]:
            im, _ = Real.picture('roaring:' + n)
            if im is not None:
                self.pictures['roaring:textures/%s.png' % n] = (a.add('roaring/' + n, im), im.shape[1], im.shape[0])
        self.used = set()                    # (kind, name) of what the frames drew since it was last emptied (Cuts)
        self.mob_tex = {k: a.add('mob/' + k, Tex.vanilla('assets/minecraft/textures/entity/%s.png' % v)) for k, v in
                        (('creeper', 'creeper/creeper'), ('enderman', 'enderman/enderman'), ('zombie', 'zombie/zombie'), ('slime', 'slime/slime'),
                         ('cave_spider', 'spider/cave_spider'), ('piglin', 'piglin/piglin'))}
        # the pack's own mobs as the game draws them (client/dev/MobCapture -> tools/mob_meshes.py): every captured id in the cast
        ids = sorted({c['id'] for c in tl.get('cast', {}).values() if c.get('id')})
        self.did, self.cuts = {}, [k['from'] for k in tl['takes']]
        self.real = {i: MM.Mob(i, a) for i in ids if MM.available(i)}
        missing = [i for i in ids if i not in self.real and not i.startswith('papon:')]
        if missing:
            print('animatic: no capture for %s (drawn as stand-ins: ./gradlew runClient -Pmobcapture=tools/finale_mobs.txt)' % ', '.join(missing))
        # Act IV's puppets (finale/Puppet: the four, Ignis, the dweller, the man from the fog): their parts, in pixels
        self.parts = []
        pf = os.path.join(OUT, 'act1_parts.json')
        for q in json.load(open(pf)) if os.path.exists(pf) else ():
            ns, path = q['texture'].split(':')
            f = os.path.join(ASSETS, path) if ns == 'papon' else os.path.join(ROOT, 'run/mobcapture/cataclysm__ignis', ns + '__' + path.replace('/', '_'))
            tex = _rgba(Image.open(f)) if os.path.exists(f) else np.ones((1, 1, 4), np.float32)
            arr = np.array(q['quads'], float).reshape(-1, 20)
            c = q['rgb']
            P = np.ascontiguousarray(arr[:, :12].reshape(-1, 4, 3))
            self.parts.append((P, np.ascontiguousarray(arr[:, 12:].reshape(-1, 4, 2) * [tex.shape[1], tex.shape[0]]), a.add('puppet/' + q['texture'], tex),
                               np.array([(c >> 16) & 255, (c >> 8) & 255, c & 255]) / 255.0, bool(q['glow']), np.zeros(len(P), bool), R.box_of(P)))
        a.bake()
        P = self.set['opaque'][0]
        # its middles, the way each face looks, the runs of it that are left out together, the walls that hide the rest
        self.house = P.mean(1), face_shades(P), R.runs(P)
        self.van_pose = self.van.pose('', 0)
        rng = np.random.default_rng(3)
        st = rng.normal(size=(500, 3))
        st[:, 1] = np.abs(st[:, 1]) + 0.08
        self.stars = st / np.linalg.norm(st, axis=1, keepdims=True)
        self.lang = json.load(open(os.path.join(ASSETS, 'lang/en_us.json')))
        self.captions = json.load(open(os.path.join(ASSETS, 'voice/captions.json')))
        self._blends, self._lt = None, np.zeros(6)
        self.poses = None if os.environ.get('PAPON_NO_POSES') else load_poses()
        try:
            self.font = ImageFont.truetype('/System/Library/Fonts/Helvetica.ttc', max(12, H // 24))
            self.small = ImageFont.truetype('/System/Library/Fonts/Menlo.ttc', max(9, H // 40))
            self.card = ImageFont.truetype('/System/Library/Fonts/Helvetica.ttc', max(16, H // 14))
        except OSError:
            self.font = self.small = self.card = ImageFont.load_default()

    def bubbles(self, img, fr, ln, t):
        """A Wisp's words over its head, as the game draws them (finale/client/WispWords: the same numbers)."""
        W, H = img.size
        eye, aim = np.array(fr['eye'], float), np.array(fr['aim'], float)
        f = (aim - eye) / np.linalg.norm(aim - eye)
        r = np.cross(f, [0, 1, 0])
        r /= max(1e-6, np.linalg.norm(r))
        u, tan = np.cross(r, f), math.tan(math.radians(fr['fov'] / 2))
        age = t - ln['at']
        al = min(1, age / 6) * min(1, max(0, (ln['until'] - t) / 8))
        text = self.lang.get(ln['key'], ln['key'])
        lay = Image.new('RGBA', img.size, (0, 0, 0, 0))
        d = ImageDraw.Draw(lay)
        for o in ln['over']:
            v = np.array(o['at'][min(len(o['at']) - 1, int(age))]) - eye
            z = float(v @ f)
            if z < 0.1 or al < 0.03:
                continue
            px = max(0.0053, min(0.022 / (z * tan), 0.0080))          # Texts.grown
            k = px * (1 + 0.12 * math.sin(min(1, age / 6) * math.pi)) * H / 2       # a pixel of the font's on the screen
            x, y = W / 2 + float(v @ r) / (z * tan) * H / 2, H / 2 - float(v @ u) / (z * tan) * H / 2
            font = self.font.font_variant(size=max(8, int(9 * k)))      # (at 6 and 7 macOS has a letter that divides by zero)
            tw = wide(font, text)
            y = max(y, H / 2 * (1 - 0.75) + 27 * k)
            x = min(max(x, tw / 2 + 6 * k + 0.015 * H), W - tw / 2 - 6 * k - 0.015 * H)
            c, fill = o['rim'], {'GREEN': (10, 60, 28), 'PURPLE': (36, 10, 60), 'RED': (60, 10, 10)}.get(o['w'], (10, 46, 48))
            rim = ((c >> 16) & 255, (c >> 8) & 255, c & 255, int(235 * al))
            box = (x - tw / 2 - 5 * k, y - 26 * k, x + tw / 2 + 5 * k, y - 8 * k)
            d.polygon([(x - 3 * k, box[3]), (x + 3 * k, box[3]), (x, y - k)], fill=rim)
            d.rounded_rectangle(box, radius=k, fill=(*fill, int(225 * al)), outline=rim, width=max(1, round(k)))
            d.text((x, y - 17 * k), text, font=font, fill=(255, 255, 255, int(255 * al)), anchor='mm')
        bar = round(H * 0.11)
        lay.paste((0, 0, 0, 0), (0, 0, W, bar))
        lay.paste((0, 0, 0, 0), (0, H - bar, W, H))
        return Image.alpha_composite(img.convert('RGBA'), lay).convert('RGB')

    def caption(self, ln, t, whole):
        """What the bar has of a line by now (client/Captions): what has been said of it, "" between its pieces."""
        ps, s = self.captions.get(ln['id']), (t - ln['at']) / 20
        return whole if ps is None else next((p[2] for p in ps if p[0] <= s < p[1]), '')

    def said(self, d, who, text, rgb):
        """A line at the foot of the picture, in as many rows as it takes (CineHud.say splits it as well)."""
        W, H, rows = self.W, self.H, [who]
        for w in text.split(' '):
            if wide(self.font, rows[-1] + w) > W * 0.86:
                rows.append('')
            rows[-1] += w + ' '
        rows = [r.rstrip() for r in rows]
        gap = H // 18
        high = max(H * 0.11, gap * len(rows) + 8)       # in the lower bar, which grows for a second row (CineHud.drawLine)
        y = H - high / 2 - gap * (len(rows) - 1) / 2
        d.rectangle((0, H - high, W, H), fill=(0, 0, 0))
        for i, r in enumerate(rows):
            x = W / 2 - wide(self.font, r) / 2
            if i == 0:
                d.text((x, y), who, fill=rgb, font=self.font, anchor='lm')
                x += wide(self.font, who)
                r = r[len(who):]
            d.text((x, y + gap * i), r, fill=(255, 255, 255), font=self.font, anchor='lm')

    def transitions(self):
        """Per actor, its clips in order: [(from, clip, the clip and the time in it that it blends from)]."""
        out = {}
        for fr in self.tl['frames']:
            for name, a in [('ghost', fr['ghost'])] + list(fr['mourners'].items()):
                if not a['shown']:
                    continue
                seq = out.setdefault(name, [])
                if not seq or seq[-1][1] != a['clip']:
                    last = seq[-1] if seq else None
                    seq.append((a['clipFrom'], a['clip'], (last[1], max(0, a['clipFrom'] - BLEND - last[0]) / 20) if last else None))
        return out

    def posed(self, rig, name, a, t, hidden=(), face=None, act=None):
        """The actor's pose as the game has it at t: GeckoLib's own (the simulator's act1_poses), else evaluated here: a new clip is asked for
        BLEND ticks early and blended into until its start."""
        if self.poses is not None:
            got = self.poses.get(t, name)
            if got is not None:
                return rig.pose_game(*got, hidden=hidden)
        if self._blends is None:                 # reads every frame: only when GeckoLib's own poses do not cover him
            self._blends = self.transitions()
        seq = self._blends.get(name, ())
        nxt = next((s for s in seq if s[0] - BLEND <= t < s[0] and s[2]), None)
        if nxt:
            return rig.pose(nxt[1], 0, hidden, face, nxt[2], (t - nxt[0] + BLEND) / BLEND, act)
        return rig.pose(a['clip'], max(0, t - a['clipFrom']) / 20, hidden, face, act=act)

    def band_mouth(self, who, t):
        """MariachiModel.talk: a band member's mouth on his recorded line, as open as it is loud."""
        for ln in self.tl.get('said', ()):
            if ln['who'] == who and ln['at'] <= t < ln['at'] + ln['ticks']:
                if not hasattr(self, 'band_env'):
                    d = json.load(open(os.path.join(ASSETS, 'voice/band.json')))
                    self.band_env = d.get('lines', d)
                env = self.band_env.get(ln['id'])
                if not env:
                    return None
                v = float(np.interp((t - ln['at']) / ln['ticks'] * (len(env) - 1), range(len(env)), env))
                o, w = 2.2 * v, 1 - .12 * v
                tt = min(1, o)
                return {'lip_low': [0, 0, 0, 0, -o, 0, 1, 1, 1], 'mouth_in': [0] * 6 + [1, max(.001, o - .2), 1], 'mouth': [0] * 6 + [w, 1, 1], 'teeth': [0] * 6 + [tt] * 3}
        return None

    def puppets(self, cv, fr):
        for d in fr.get('puppets', ()):
            c = d['tint']
            tint = np.array([(c >> 16) & 255, (c >> 8) & 255, c & 255]) / 255.0 * d['light']
            mode, alpha, at = R.OPAQUE if d['alpha'] > 0.99 else R.BLENDZ, float(d['alpha']), d['at']
            for m in d['parts']:
                self.used.add(('part', m[0]))
                P, UV, tid, rgb, glow, dark, box = self.parts[m[0]]
                B = np.array(m[1:], float).reshape(3, 4)
                A = B.copy()
                A[:, 3] += at
                if cv.unseen(box, A):
                    continue
                W = P @ B[:, :3].T + B[:, 3] + np.array(at)
                cv.quads(W, UV, tid, R.paint(W, rgb if glow else rgb * tint, False, glow, dark, WHITE), mode, alpha)

    def prop(self, cv, name, m, level, alpha=1.0, skin='', glow=WHITE, dim=None, neon=False):
        mesh = self.meshes[name]
        self.used.add(('mesh', name))
        if cv.unseen(mesh.box, m):
            return
        base = light_rgb(np.array([level]))[0]
        if dim is not None:
            base = base * dim[:3] + dim[3:]
        else:
            base = np.minimum(1, base * self.moon)
        if isinstance(mesh, Real):
            P, UV, tid = mesh.frames[int(self.now) % len(mesh.frames)]
            P = P @ m[:3, :3].T + m[:3, 3]
            cv.quads(P, UV, tid, R.paint(P, WHITE if mesh.glow else base, dim is not None, mesh.glow, np.zeros(len(P), bool), glow), R.BLENDZ if mesh.glow else R.OPAQUE, 1.0)
            return
        P = mesh.P @ m[:3, :3].T + m[:3, 3]
        cv.quads(P, mesh.UV, mesh.tid.get(skin, mesh.tid['']), R.paint(P, WHITE if neon else base, dim is not None, neon, mesh.glow, glow),
                 R.OPAQUE if alpha >= 0.999 else R.BLENDZ, alpha)

    def placed(self, p, scale=1.0, dy=0.0):
        return placed_at(p['at'], p['yaw'], p['pitch'], p['roll'], scale, dy)

    def draw_van(self, cv, fr):
        v = fr['van']
        # the driver's door: swung open as he pulls it, shut after him (the van's own door_open / door_close)
        c, t = self.tl['cues'], fr['t']
        shut = c['door_close'] - 6
        pose = self.van_pose if t < c['door'] else self.van.pose('door_open', (t - c['door']) / 20) if t < shut else self.van.pose('door_close', (t - shut) / 20)
        k = v.get('form', 1)
        if k <= 0:
            return
        if not cv.sees(v['at'], self.van.reach * v.get('scale', 1)):
            return
        # his summoned ghost of it (OfrendaScript.VAN_TINT, full bright): squashed up from nothing as CaravanRenderer.preRender draws it
        P, UV, shade = self.van.world(T(*v['at']) @ Ry(180 - v['yaw']) @ Rx(v.get('pitch', 0)) @ Rz(v.get('roll', 0)) @ S(v.get('scale', 1)) @ np.diag([k, k * (0.8 + 0.2 * k) if k < 1 else 1, k, 1]), *pose)
        cv.quads(P, UV, self.van.tid, (0.45 + 0.55 * shade[:, None]) * VAN_TINT, R.BLENDZ, VAN_ALPHA)
        if v['engine'] and v['engineFor'] > 3:
            cv.quads(P, UV, self.van_glow, np.ones((len(P), 3)), R.ADD, 0.9)

    def road_actors(self, cv, fr):
        """Act II's actors: the pig (Minecraft's own model and texture), its porkchop, its ghost (sat up on the seat, his blue), the
        chicken jockey, and La Mano (tools/finale_mobs.py)."""
        r = fr.get('road')
        if not r:
            return
        t = fr['t']

        def lit(at):
            return self.lit(at)

        def mob(model, c, tid, rgb, mode=R.OPAQUE, alpha=1.0, rump=False):
            M = T(*c['at']) @ Ry(180 - c['yaw'])
            if rump:
                # sat up about its rump, not its feet (Road.RUMP_BACK/RUMP_UP; OfrendaScript.pigGhost)
                ry = math.radians(c['yaw'])
                w = np.array([math.sin(ry) * RUMP_BACK, RUMP_UP, -math.cos(ry) * RUMP_BACK])
                pl = np.linalg.inv(Ry(180 - c['yaw'])[:3, :3]) @ w
                M = M @ T(*pl) @ Rz(c.get('roll', 0)) @ Rx(c.get('pitch', 0)) @ T(*-pl)
            else:
                M = M @ Rz(c.get('roll', 0)) @ Rx(-c.get('pitch', 0))
            P, UV = MOBS.to_world(model, M)
            cv.quads(P, UV, tid, np.asarray(rgb)[None, None, :] * shade_of(P)[:, None, None], mode, alpha)

        if r['pig']['shown']:
            # its legs: QuadrupedModel's walk (cos(walk * 0.6662) * 1.4 * speed), by how far it has come; still once it stands
            w = r['pig'].get('walked', 0)
            moving = 1.0 if 0.05 < w < PIG_WALK - 0.05 else 0.0
            swing = 0.9 * moving * math.cos(w * 2.6)
            mob(MOBS.pig(swing) if swing else self.pig_model, r['pig'], self.pig_tex, lit(r['pig']['at']))
        if r['porkchop']['shown']:
            c = np.array(r['porkchop']['at'])
            k = 0.32
            P = np.array([[c + [-k, 0.03, -k], c + [k, 0.03, -k], c + [k, 0.03, k], c + [-k, 0.03, k]]])
            cv.quads(P, np.array([[[0, 0], [16, 0], [16, 16], [0, 16]]], float), self.chop_tex, lit(c))
        if r.get('jockey', {}).get('shown'):
            j = r['jockey']
            flap = t * 1.3
            mob(MOBS.chicken(flap), j, self.chicken_tex, lit(j['at']))
            rider = dict(j, at=list(np.add(j['at'], [0, 0.42, 0.05])))
            mob(MOBS.baby_zombie_riding(math.sin(t * 0.9) * (1 if t > self.tl['cues'].get('concert', 0) else 0.3)), rider, self.zombie_tex, lit(j['at']))
        h = r['hand']
        if h['shown']:
            P, C = MOBS.faces(MOBS.hand(h))
            # El Gigante's bone, lit on its own as the fight draws it (full bright), with a cold shine round it
            cv.quads(P, np.zeros((len(P), 4, 2)), self.white, (C * shade_of(P)[:, None])[:, None, :])
            R.glows(np.array(h['wrist'], float)[None], np.array([7.0]), np.array([[0.35, 0.95, 0.75]]), np.array([0.18]),
                    cv.eye, cv.r, cv.u, cv.f, cv.focal, cv.color, cv.depth)
        if r['pigGhost']['shown']:
            g = r['pigGhost']
            mob(MOBS.pig(0.0, g.get('headPitch', 0), -g.get('headYaw', 0)), g, self.pig_ghost_tex, (1, 1, 1), R.BLENDZ, 0.82, rump=True)

    def show(self, at):
        """The show's light at a place: its first three multiply the ordinary light, the last three add (R.lights)."""
        R.lights(float(at[0]), float(at[1]), float(at[2]), *self.lamps, self._lt)
        return self._lt

    def lit(self, at):
        s = self.show(at)
        # sunk in the ground outside the window: lit where he looks in (Room.litFrom)
        q = (at[0], 82.5, 565.5) if at[1] < 76 and 554 < at[2] < 566 else (at[0], at[1] + 0.5, at[2])
        return np.clip(light_rgb(block_level(q))[0] * s[:3] + s[3:], 0, 1)

    def acting(self, real, name, x, t):
        """A mob in its act at `t`, blended out of the one before for five ticks when it changes within a shot (client/LineCast.did)."""
        clip, since = x.get('anim') or '', x.get('since', 0)
        if clip not in real.clips and clip.rstrip('23') in real.clips:
            clip = clip.rstrip('23')                         # another of its dances, and it has but the one (client/MobActs.clip)
        clip = clip if clip in real.clips else 'walk' if x.get('walk', 0) > 0.02 else 'idle'
        take = bisect_right(self.cuts, t)
        d = self.did.get(name)
        if d is None or d[0] != clip or d[1] != since:
            on = d is not None and 0 <= t - d[3] < 4 and take == d[4]
            d = self.did[name] = [clip, since, t, t, take, d[0] if on else None, d[1] if on else 0]
        d[3], d[4] = t, take
        now = real.quads(clip, t - since)
        return MM.Into(real.quads(d[5], t - d[6]), now, (t - d[2]) / 5) if d[5] is not None and t - d[2] < 5 else now

    def line_actors(self, cv, fr):
        """Act III's line (finale/Rope.CAST, exported per frame as "rope"): the vanilla mobs on their own models and textures (what the
        game draws, or its stand-in when the mob's mod is missing: Who.fallback), the modded ones as boxes the simulator's size."""
        cast = self.tl.get('cast', {})
        for name, x in (fr.get('rope') or {}).items():
            if any(d['who'] == name for d in fr.get('puppets', ())):
                continue                                     # posed by the scene itself (Show.ignis, Bosses.rig)
            x = {**cast.get(name, {}), **x}
            at, yaw, k = x['at'], x['yaw'], x['size']
            real = self.real.get(x['id'])
            if real is not None and x.get('anim') != 'horn' and not cv.sees(at, real.reach * k * (max(1, x.get('variant', 1)) if x['id'] == 'minecraft:slime' else 1)):
                continue                                     # nowhere in the picture
            if real is not None and x.get('anim') != 'horn':
                # the real mob: its own quads at this moment of its idle or walk loop, turned and leaned as the act says
                mob = self.acting(real, name, x, fr['t'])
                self.used.add(('mob', x['id']))
                if x['id'] == 'minecraft:slime':
                    k *= max(1, x.get('variant', 1))         # recorded at size 1: LineCast sets the size (Slime.setSize)
                A = placed_at(at, -yaw, x.get('pitch', 0), -x.get('roll', 0), k)
                if len(mob.at('M')) and not cv.unseen(mob.box(), A):
                    P, UV, tid, C, mode = mob
                    P = (P.reshape(-1, 3) @ A[:3, :3].T + A[:3, 3]).reshape(-1, 4, 3)
                    cv.quads(P, UV, tid, R.paint_mob(P, C, mode, WHITE if x.get('own') else self.lit(at)), mode)
                continue
            head = (x.get('headPitch', 0), x.get('headYaw', 0))
            walk = 0.6 * math.sin(fr['t'] * 0.7) if x.get('walk', 0) > 0.02 else 0.0
            lit = self.lit(at)
            kind = x['id'].split(':')[1]
            M = T(*at) @ Ry(180 - yaw) @ Rx(-x.get('pitch', 0)) @ Rz(x.get('roll', 0))
            if kind == 'finale_mourner':
                # Act IV's Papons (the roadie, the bartender, the girls): the mourners' rig, hat and size from the variant (Room.papon)
                v = int(x.get('variant', 0))
                hidden = tuple(h for i, h in enumerate(('sombrero', 'cap', 'lady')) if v // 1000 != i + 1) + ('candle', 'taco', 'flame')
                Mp, vis = self.mourner.pose(x.get('anim') or 'm_idle', max(0, fr['t'] - x.get('since', 0)) / 20, hidden, x.get('face'))
                P, UV, shade = self.mourner.world(M @ S(k * (v % 1000) / 100), Mp, vis)
                cv.quads(P, UV, self.mourner.tid, lit[None, :] * shade[:, None])
                continue
            if x.get('anim') == 'horn':
                continue                      # finale/Horns: a puppet
            if kind == 'mariachi':
                # the trumpeter (BandRole.TRUMPET_1) on his own rig, in the clips client/LineCast asks for (a black box until 2026-12-21)
                clip = {'out': 'march_trumpet', 'in': 'march_trumpet', 'mop': 'fin_mop', 'double': 'fin_double', 'wave': 'fin_wave',
                        'hyped': 'hype_trumpet', 'maestro': 'fin_maestro'}.get(x.get('anim'), 'ready_trumpet')
                Mp, vis = self.mariachi.pose(clip, max(0, fr['t'] - x.get('since', 0)) / 20, MARIACHI_HIDDEN if clip == 'fin_maestro' else TRUMPETER_HIDDEN, self.band_mouth(name, fr['t']))
                wide_, tall_ = (1.12, 1.22) if clip == 'fin_maestro' else (1, 1.02)     # (BandRole)
                P, UV, shade = self.mariachi.world(M @ np.diag([MARIACHI * wide_ * k, MARIACHI * tall_ * k, MARIACHI * wide_ * k, 1]), Mp, vis)
                cv.quads(P, UV, self.mariachi.tid, lit[None, :] * shade[:, None])
                continue
            model, tex, sc = None, None, k
            if kind == 'creeper':
                model, tex = MOBS.creeper(head, walk), 'creeper'
                sw = x.get('k', 0)
                sc = k * (1 + 0.1 * sw)
            elif kind == 'enderman':
                model, tex = MOBS.enderman(head, walk), 'enderman'
            elif kind == 'slime':
                model, tex = MOBS.slime(), 'slime'
                sq = x.get('k', 0)
                M = M @ np.diag([1 + 0.25 * sq, 1 - 0.25 * sq, 1 + 0.25 * sq, 1])
                sc = k * 0.999 * max(1, x.get('variant', 1))
            elif kind == 'swarm_spider' or kind == 'cave_spider':
                model, tex, sc = MOBS.spider(head, walk), 'cave_spider', k * 0.7 * (0.6 if kind == 'swarm_spider' else 1)
            elif kind in ('mutant_zombie', 'zombie'):
                model, tex, sc = MOBS.humanoid(head, walk, math.pi / 2 if x.get('anim') != 'grab' else math.pi * 0.95), 'zombie', k * x['h'] / 2.0
            if model is not None:
                P, UV = MOBS.to_world(model, M @ S(sc))
                cv.quads(P, UV, self.mob_tex[tex], lit[None, None, :] * shade_of(P)[:, None, None], R.OPAQUE)
                continue
            P, C = MOBS.faces(MOBS.standin(kind, x['hx'], x['hz'], x['h'], head))
            P = P * k
            P = P.reshape(-1, 3) @ M[:3, :3].T + M[:3, 3]
            P = P.reshape(-1, 4, 3)
            cv.quads(P, np.zeros((len(P), 4, 2)), self.white, ((C * lit) * shade_of(P)[:, None])[:, None, :])

    def line_props(self, cv, fr):
        """Act III's props (finale/Rope.props: the rope, its posts, the doors, the cane) and the Skyline beside the van."""
        self.now = fr['t']
        for p in fr.get('props', ()):
            lv = block_level(np.array(p['at']) + [0, 0.5, 0])[0]
            self.prop(cv, p['mesh'], self.placed(p, p.get('scale', 1)), lv, dim=self.show(p['at']) if fr.get('light') else None, neon=p['mesh'] == 'banner')
        sk = self.tl.get('skyline')
        if sk and fr['t'] >= sk['from']:
            lv = block_level(np.array(sk['at']) + [0, 1, 0])[0]
            self.prop(cv, 'skyline', T(*sk['at']) @ Ry(180 - sk['yaw']), lv, dim=self.show(sk['at']))

    def draw_ghost(self, cv, fr, t):
        g = fr['ghost']
        if g['shown']:
            M, vis = self.posed(self.ghost, 'ghost', g, t, face=fr.get('ghostFace'), act=fr.get('act', {}).get('ghost'))
            E = T(*g['at']) @ Ry(180 - g['yaw']) @ Rx(g.get('pitch', 0)) @ Rz(g.get('roll', 0)) @ S(g['scale'])
            P, UV, shade = self.ghost.world(E, M, vis)
            # he shines on his own (FinaleActorRenderer lights him fully); his faces keep a little of their shade
            cv.quads(P, UV, self.ghost.tid, np.array(GHOST_TINT) * (0.45 + 0.55 * shade[:, None]), R.BLENDZ, GHOST_ALPHA * g.get('alpha', 1))
        k = fr.get('ghostTicket')
        if k and k['shown']:
            self.prop(cv, 'ticket', self.placed(k, k['scale']), 15, alpha=k.get('alpha', 0.85))

    def fx(self, cv, fr):
        f = fr.get('fx') or {}
        q = f.get('quads') or []
        if q:                                 # 4 corners, r g b, alpha at corners 0-1 and 2-3, additive?
            a = np.array(q, float)
            for add in (0, 1):
                b = a[a[:, 17] == add]
                alpha = np.stack([b[:, 15], b[:, 15], b[:, 16], b[:, 16]], -1)
                cv.quads(b[:, :12].reshape(-1, 4, 3), np.zeros((len(b), 4, 2)), self.white, b[:, 12:15], R.ADD if add else R.BLEND, alpha)
        for p in f.get('pictures') or []:     # another mod's own: 4 corners, a u v each (OfrendaFx.Picture)
            tid, w, h = self.pictures.get(p['texture'], (None, 0, 0))
            if tid is not None:
                b = np.array(p['at'], float)
                cv.quads(b[:12].reshape(1, 4, 3), (b[12:].reshape(4, 2) * (w, h))[None], tid, np.ones((1, 3)), R.BLEND, 1.0)
        g = f.get('glows') or []
        if g:
            a = np.array(g, float)
            R.glows(a[:, :3], a[:, 3], a[:, 4:7], a[:, 7], cv.eye, cv.r, cv.u, cv.f, cv.focal, cv.color, cv.depth)

    def backdrop(self, cv, fr, bare):
        """The sky, the stars and the ground, where the set left them open (bare: how far they are)."""
        ms = [m for m in fr['mourners'].values() if m['shown'] and m['at'][1] < 66]
        sh = np.array([(m['at'][0], m['at'][2], SHADOW * m['size'] * 1.3, 0.5 * max(0, 1 - (m['at'][1] - 64) / 2)) for m in ms] or [(0, 0, 1, 0)], float)
        off = [int(self.atlas.table[i, 0]) for i in self.ground]
        R.backdrop(cv.eye, cv.r, cv.u, cv.f, cv.focal, cv.color, cv.depth, bare, self.atlas.data, *off, GRASS_TINT.astype(float),
                   NIGHT_SKY.astype(float) * self.moon, WARM.astype(float) * self.moon, CANDLES.astype(float), float(CANDLE_LEVEL), sh)
        c = self.stars * 100
        z = c @ cv.f
        ok = z > 0
        px = (cv.W / 2 + cv.focal * (c @ cv.r)[ok] / z[ok]).astype(int)
        py = (cv.H / 2 - cv.focal * (c @ cv.u)[ok] / z[ok]).astype(int)
        b = np.linspace(0.3, 0.8, len(c))[ok]
        R.stars(px, py, b, self.aa, cv.color, cv.depth, bare)

    def mourners(self, cv, fr, t):
        for name, m in fr['mourners'].items():
            if not m['shown']:
                continue
            held = m.get('hold') or ''
            hidden = {1: ('cap', 'lady'), 2: ('sombrero', 'lady')}.get(m['hat'], ('sombrero', 'cap', 'lady'))
            hidden += tuple(b for b in ('candle', 'taco') if b != held.split('_')[0]) + (('flame',) if held != 'candle' else ())
            M, vis = self.posed(self.mourner, name, m, t, hidden, fr.get('mournerFaces', {}).get(name), fr.get('act', {}).get(name))
            E = T(*m['at']) @ Ry(180 - m['yaw'])
            P, UV, shade = self.mourner.world(E @ S(m['size']), M, vis)
            lv = block_level(np.array(m['at']) + [0, 0.5, 0])[0]
            lv = max(lv, 10 * fr.get('ghostLight', 0) - 0.8 * math.dist(m['at'], fr['ghost']['at'])) if fr['ghost']['shown'] else lv
            cv.quads(P, UV, self.mourner.tid, np.minimum(1, light_rgb(np.array([lv]))[0] * self.moon) * shade[:, None])
            if held and held.split('_')[0] not in ('candle', 'taco'):
                G = self.mourner.bone_game(M, 'arm_r')
                px, py, pz = self.mourner.pivot_game('arm_r')
                k = E @ S(m['size'] / 16) @ G @ T(px - 2, py - 7, -1)
                k = k @ T(1.5, 0, -4) @ S(0.7) if held == 'plate' else k @ S(0.9) if held == 'hanky' else k
                self.prop(cv, held, k @ S(16), lv)

    def draw(self, fr):
        """The scene itself (no lettering) as H x W x 3 bytes."""
        # from the picture on, everything is at the instant it was taken (Ofrenda.held): every clip, mouth, recorded mob and clock below reads this time
        fr = {**fr, 't': min(fr['t'], self.tl['cues'].get('flash4', 1e9))}
        aa, t = self.aa, fr['t']
        cv = Canvas(self.W * aa, self.H * aa, fr['eye'], fr['aim'], fr['fov'], fr.get('roll', 0), self.atlas)
        R.ground(cv.cam, cv.depth)
        bare = cv.depth.copy()
        self.lamps = lamps(fr)
        self.moon = self.lamps[0] if len(self.lamps[0]) == 3 else np.ones(3)       # Show.moon: over everything out of doors before the venue
        cv.wall = R.walls(self.set['walls'], cv.cam, cv.W, cv.H)
        P, UV, tid, rgb = self.set['opaque']
        mid, shade, box = self.house
        cv.quads(*R.house(P, UV, tid, rgb, mid, shade, box, *(self.lamps if fr.get('light') or fr.get('keys') else NO_LAMPS), cv.wall, cv.cam, cv.W, cv.H))
        self.backdrop(cv, fr, bare)
        an = self.tl['anchors']
        lit = block_level(np.array(an['altar']) + [0, 0, 1])[0]
        blue = fr.get('flames', 0)
        self.prop(cv, 'altar', T(*an['altar']), lit, skin='blue' if blue > 0.5 else '')
        ph = fr.get('photo') or {'at': an['photo'], 'yaw': 0, 'pitch': -6, 'roll': 0, 'skin': ''}
        self.prop(cv, 'frame', self.placed(ph), max(lit, 15 * fr.get('glow', 0)), skin=ph['skin'])
        self.prop(cv, 'toque', T(*an['toque']) @ Ry(18) @ S(0.8), lit)
        self.prop(cv, 'mustache', T(*an['mustache']) @ Ry(-14), lit)
        if fr.get('plate'):
            self.prop(cv, 'plate', T(*an['plate']) @ Ry(8) @ S(0.8), lit)
        if fr.get('flower'):
            self.prop(cv, 'flower', T(*an['flower']) @ Ry(64) @ Rx(90), lit)
        tk = fr['ticket']
        if tk['shown']:
            self.prop(cv, 'ticket', self.placed(tk, 0.6, 0.02), max(lit, block_level(np.array(tk['at']))[0]))
        if fr.get('flagDown'):
            self.prop(cv, 'flag', T(*an['dropped_flag']) @ Ry(30) @ Rx(90) @ S(0.66), lit)
        P, rgb = self.road
        if len(P):
            cv.quads(P, np.zeros((len(P), 4, 2)), self.white, rgb)
        self.road_actors(cv, fr)
        self.line_props(cv, fr)
        self.line_actors(cv, fr)
        self.puppets(cv, fr)
        self.mourners(cv, fr, t)
        # the van and him, both see-through: drawn as OfrendaScript does (the farther first; in the van, him first)
        v, g = fr['van'], fr['ghost']
        ghost_first = in_van(self.tl, t) or math.dist(g['at'], fr['eye']) > math.dist(np.add(v['at'], [0, 1, 0]), fr['eye'])
        if ghost_first:
            self.draw_ghost(cv, fr, t)
        self.draw_van(cv, fr)
        if not ghost_first:
            self.draw_ghost(cv, fr, t)
        P, UV, tid, rgb = self.set['blend']   # glass, far to near
        o = np.argsort(-((P.mean(1) - cv.eye) @ cv.f))
        cv.quads(P[o], UV[o], tid[o], rgb[o], R.BLEND)
        self.fx(cv, fr)
        R.finish(cv.color, cv.depth, float(fr.get('flash', 0)), np.array([0.78, 0.92, 1.0]))
        return R.bytes_of(cv.color, aa)

    def frame(self, fr):
        return self.overlay(Image.fromarray(self.draw(fr)), fr)

    def logo(self, img, k):
        look = self.tl.get('look') or {}
        W, H = img.size
        if not hasattr(self, 'logo_art'):
            art = Image.open(os.path.join(ASSETS, 'textures/gui/groid_pack_og.png')).convert('RGBA')
            w = int(min(W * look.get('logo', 0.62), H * 0.8 * art.width / art.height))
            self.logo_art = art.resize((w, w * art.height // art.width), Image.LANCZOS)
        art = self.logo_art
        img = Image.blend(img, Image.new('RGB', img.size, 0), k * look.get('logoDim', 0.35)).convert('RGB')
        img.paste(art, ((W - art.width) // 2, (H - art.height) // 2), art.getchannel('A').point(lambda a: int(a * k)))
        return img

    def overlay(self, img, fr):
        W, H = img.size
        t = fr['t']
        g = fr.get('grade')                   # OfrendaCamera.grade -> the engine's Grade: wash, then vignette (as OfrendaScript.hud)
        if g and (g[0] > 0.004 or g[2] > 0.004):
            a = np.asarray(img).astype(np.float32) / 255
            wc = np.array([(g[3] >> 16) & 255, (g[3] >> 8) & 255, g[3] & 255], np.float32) / 255
            a = a * (1 - g[2]) + wc * g[2]
            yy, xx = np.mgrid[0:H, 0:W]
            edge = np.minimum(np.minimum(xx / W, 1 - xx / W), np.minimum(yy / H, 1 - yy / H)) / 0.22
            k = (1 - np.clip(edge, 0, 1)) ** 2 * g[0] * 120 / 255
            vc = np.array([(g[1] >> 16) & 255, (g[1] >> 8) & 255, g[1] & 255], np.float32) / 255
            a = a * (1 - k[..., None]) + vc * k[..., None]
            img = Image.fromarray((np.clip(a, 0, 1) * 255).astype(np.uint8))
        if fr.get('mirror'):                  # OfrendaScript.mirrorFrame: the rear-view mirror round the picture
            m = Image.new('L', img.size, 255)
            md = ImageDraw.Draw(m)
            ww, wh = int(W * 0.8), int(H * 0.5)
            md.rounded_rectangle(((W - ww) // 2, (H - wh) // 2, (W + ww) // 2, (H + wh) // 2), radius=wh // 2, fill=0)
            img = Image.composite(Image.new('RGB', img.size, (21, 24, 28)), img, m)
            ImageDraw.Draw(img).rounded_rectangle(((W - ww) // 2, (H - wh) // 2, (W + ww) // 2, (H + wh) // 2), radius=wh // 2,
                                                  outline=(110, 130, 150), width=max(1, H // 360))
        d = ImageDraw.Draw(img)
        ti = fr.get('title')
        if ti:                                # OfrendaScript.title: a player's name, slammed on over the lower left
            name, part, al, since = ti
            k = 1 + 0.5 * max(0, 1 - since / 4) ** 2
            big = impact(max(12, int(H / 7.2 * k)))
            sm = impact(max(8, H // 20))
            lay = Image.new('RGBA', img.size, (0, 0, 0, 0))
            ld = ImageDraw.Draw(lay)
            x, y = W // 14 - int(W * 0.05 * max(0, 1 - since / 5)), int(H * 0.80)
            w = wide(big, name)
            ld.rectangle((0, y - H // 11, x + w + H // 16, y + H // 11), fill=(10, 8, 14, int(150 * al)))
            ld.rectangle((0, y + H // 11, x + w + H // 16, y + H // 11 + max(2, H // 120)), fill=(255, 196, 60, int(255 * al)))
            ld.text((x, y), name, font=big, fill=(255, 255, 255, int(255 * al)), anchor='lm')
            ld.text((x, y - H // 11 - H // 60), part, font=sm, fill=(255, 196, 60, int(255 * al)), anchor='ls')
            img = Image.alpha_composite(img.convert('RGBA'), lay).convert('RGB')
            d = ImageDraw.Draw(img)
        if fr.get('white'):                   # the Harbinger's flash
            img = Image.blend(img, Image.new('RGB', img.size, (255, 255, 255)), min(1, fr['white']))
        if fr.get('logo', 0) > 0.004:         # OfrendaScript.logo: the pack's title over the still picture, the picture darker behind it
            img = self.logo(img, fr['logo'])
        black = fr.get('black', 0)
        if black > 0.002:
            img = Image.blend(img, Image.new('RGB', img.size, 0), min(1, black))
        d = ImageDraw.Draw(img)
        bar = round(H * 0.11 * min(1, t * 0.12))        # CineHud's letterbox: what it covers is not in the picture
        if bar:
            d.rectangle((0, 0, W, bar - 1), fill=(0, 0, 0))
            d.rectangle((0, H - bar, W, H), fill=(0, 0, 0))
        card = fr.get('card', 0)
        if card > 0.02:
            text = self.lang['cine.papon.finale.days_later']
            v = int(255 * card)
            d.text((W / 2, H / 2), text, fill=(v, v, v), font=self.card, anchor='mm')
        if fr.get('thanks', 0) > 0.02:        # OfrendaScript.words: the last words, on the black
            text, v, font = self.lang['cine.papon.finale.thanks'], int(255 * fr['thanks']), self.card
            if wide(font, text) > W * 0.9:
                font = font.font_variant(size=int(font.size * W * 0.9 / wide(font, text)))
            d.text((W / 2, H / 2), text, fill=(v, v, v), font=font, anchor='mm')
        # one line at a time: the next one takes the last one's place (CineHud.say)
        last = max((ln['at'] for ln in list(self.tl['lines']) + list(self.tl.get('said', ())) + [x for x in self.tl.get('texts', ()) if 'over' not in x] if ln['at'] <= t), default=-1)
        for ln in self.tl['lines']:
            if ln['at'] == last and t < ln['at'] + ln['ticks'] + 16:
                text = self.caption(ln, t, self.lang.get('speech.papon.boss2.' + ln['id'], '[' + ln['id'] + ']'))
                if text:
                    self.said(d, 'Papon: ', text, (255, 196, 60))
        for ln in self.tl.get('said', ()):
            if ln['at'] == last and t < ln['at'] + ln['ticks'] + 16:
                who = ln['name'] + ': '
                key = 'speech.papon.cast.' + ln['id'][5:] if ln['id'].startswith('cast_') else 'speech.papon.band.' + ln['id']
                text = self.lang.get(key, self.lang.get('speech.papon.finale.' + ln['id'], '[' + ln['id'] + ']'))
                c = ln['color']
                text = self.caption(ln, t, text)
                if text:
                    self.said(d, who, text, ((c >> 16) & 255, (c >> 8) & 255, c & 255))
        for ln in self.tl.get('texts', ()):   # the ones with no voice (finale/Texts)
            if 'over' in ln:
                if ln['at'] <= t < ln['until']:
                    img = self.bubbles(img, fr, ln, t)
                    d = ImageDraw.Draw(img)
            elif ln['at'] == last and t < ln['at'] + ln['ticks'] + 16:
                c = ln['color']
                self.said(d, ln['name'] + ': ', self.lang.get(ln['key'], ln['key']), ((c >> 16) & 255, (c >> 8) & 255, c & 255))
        take = next((k for k in self.tl['takes'] if k['from'] <= t < k['to']), None)
        if self.clean:
            return img
        info = 't %4d  %5.1fs  %s %s  fov %.0f%s' % (t, t / 20, take['name'] if take else '-', take['size'] if take else '',
                                                     fr['fov'], '  CUT' if fr.get('cut') else '')
        d.text((6, 4), info, fill=(255, 255, 120) if fr.get('cut') else (200, 200, 200), font=self.small)
        return img


# ---------------------------------------------------------------- shortcuts: a camera to try, a clip on its own


def mark(fr, spec):
    """A point by name in a frame: x,y,z, or ghost (his eyes), rope:<name> (its chest), van, skyline, each with +dx,dy,dz after it."""
    off = np.zeros(3)
    if '+' in spec:
        spec, o = spec.split('+', 1)
        off = np.array([float(v) for v in o.split(',')])
    if spec == 'ghost':
        p = fr.get('ghostEye') or np.add(fr['ghost']['at'], [0, 1.4, 0])
    elif spec.startswith('rope:'):
        r = fr['rope'][spec[5:]]
        p = np.add(r['at'], [0, _scene.tl['cast'][spec[5:]]['h'] * r['size'] * 0.6, 0])
    elif spec == 'van':
        p = np.add(fr['van']['at'], [0, 1.05, 0])
    elif spec == 'skyline':
        p = np.add(_scene.tl['skyline']['at'], [0, 0.8, 0])
    else:
        p = [float(v) for v in spec.split(',')]
    return np.asarray(p, float) + off


def camera_override(at, spec):
    """--cam: every frame looked at through this camera instead; the Java for it printed once (relative to Rope.Y in Act III)."""
    fov = None
    if '@' in spec:
        spec, f = spec.rsplit('@', 1)
        fov = float(f)
    eye_s, aim_s = spec.split('>')
    printed = []

    def at2(t):
        fr = dict(at(t))
        fr['eye'], fr['aim'] = list(mark(fr, eye_s)), list(mark(fr, aim_s))
        if fov:
            fr['fov'] = fov
        fr['cut'] = False
        if not printed:
            printed.append(1)
            e = fr['eye']
            y = e[1] - 80 if e[1] > 75 else None
            ey = 'y + %.2f' % y if y is not None else '%.2f' % e[1]
            tgt = {'ghost': 'him(t)', 'van': 'van(t).at()', 'skyline': 'Rope.SKYLINE.add(0, 0.8, 0)'}.get(aim_s.split('+')[0])
            if aim_s.startswith('rope:'):
                tgt = 'at("%s", t, 0.6)' % aim_s[5:].split('+')[0]
            if tgt is None:
                tgt = 'new Vec3(%.2f, %.2f, %.2f)' % tuple(fr['aim'])
            print('  Cam.look(new Vec3(%.2f, %s, %.2f), %s, %.0fF)' % (e[0], ey, e[2], tgt, fr['fov']))
        return fr
    return at2


def clip_sheet(scene, tl, clip, n, W, H):
    """--clip: his clip played on its own on the forecourt, n moments of it, each from the front, the side and three-quarters."""
    anims = json.load(open(os.path.join(ASSETS, 'animations/entity/papon_finale.animation.json')))['animations']
    key = 'animation.papon_finale.' + clip
    if key not in anims:
        sys.exit('no clip ' + clip)
    length = float(anims[key].get('animation_length', 2))
    base = tl['frames'][-1]
    spot = np.array([22.0, 80.55, 548.0])
    shots = []
    for i in range(n):
        tt = length * i / max(1, n - 1) * 20
        for view, ang in (('front', 0), ('side', 90), ('3/4', 35)):
            fr = dict(base, t=-1, mourners={}, rope={}, props=[], fx={}, flash=0, black=0, card=0, mirror=False, road=None,
                      ticket={'shown': False}, ghostTicket=None, cut=False, roll=0)
            fr['van'] = dict(base['van'], form=0)
            fr['ghost'] = dict(base['ghost'], at=list(spot), yaw=0, clip=clip, clipFrom=-1 - tt, shown=True, scale=1.3, pitch=0, roll=0, alpha=1)
            r = math.radians(ang)
            fr['eye'] = list(spot + [math.sin(r) * -4.2, 1.3, math.cos(r) * 4.2])
            fr['aim'] = list(spot + [0, 1.0, 0])
            fr['fov'] = 50
            img = scene.frame(fr)
            ImageDraw.Draw(img).text((6, H - 18), '%s %.2fs %s' % (clip, tt / 20, view), fill=(255, 255, 160), font=scene.small)
            shots.append((tt, '', img))
    out = os.path.join(OUT, 'clip_%s.png' % clip)
    sheet(shots, out, W, H, 3)
    return out


# ---------------------------------------------------------------- workers

_scene = None


_tries = []                                 # frames made by hand (--cam), for the workers


def _try(i):
    return _scene.frame(_tries[i]).tobytes()


def _render(n):
    return _scene.frame(_scene.tl['frames'][n]).tobytes()


# ---------------------------------------------------------------- the film in pieces, each kept while nothing in it changes


def file_sig(*paths):
    return [hashlib.sha1(open(p, 'rb').read()).hexdigest() if os.path.exists(p) else '' for p in paths]


class Cuts:
    """The film a take at a time (long ones in parts): each piece is drawn and encoded by one worker, straight into its own file in
    build/finale/cache/cuts, and kept. A piece is drawn again only when something in it changed: its frames and poses, the lines and words over
    it, the set, the meshes, puppets and mobs it shows, this script or its modules, the size, rate and quality asked for."""

    DIR, KEEP, LONG = os.path.join(OUT, 'cache', 'cuts'), 3e9, 8 * 20       # bytes kept; the longest piece in ticks

    def __init__(self, scene, tl, fps, crf, fresh=False):
        self.s, self.tl, self.fps, self.crf, self.fresh, self.sigs = scene, tl, fps, crf, fresh or scene.poses is None, {}
        os.makedirs(self.DIR, exist_ok=True)
        here = os.path.dirname(os.path.abspath(__file__))
        rigs = ['%s/entity/%s' % (d, n) for d, ns in (('geo', ('finale_ghost.geo.json', 'finale_mourner.geo.json', 'mariachi.geo.json', 'caravan.geo.json')),
                ('animations', ('papon_finale.animation.json', 'papon_mourner.animation.json', 'mariachi.animation.json', 'caravan.animation.json')),
                ('textures', ('finale_ghost.png', 'finale_mourner.png', 'mariachi.png', 'caravan.png', 'caravan_lamps.png'))) for n in ns]
        still = {k: tl.get(k) for k in ('anchors', 'photos', 'skyline', 'look', 'cues', 'rate')}
        base = {k: v for k, v in tl.get('base', {}).items()}
        self.same = json.dumps([scene.W, scene.H, scene.aa, scene.clean, fps, crf, still, base, tl['cast'] if 'cast' in tl else 0, scene.lang['cine.papon.finale.days_later'],
                                hashlib.sha1(b''.join(np.ascontiguousarray(a).tobytes() for k in ('opaque', 'blend') for a in scene.set[k])).hexdigest(),
                                file_sig(*(os.path.join(here, f) for f in ('finale_animatic.py', 'finale_raster.py', 'finale_mobs.py', 'mob_meshes.py', 'pose_solver.py', 'anim_preview.py')),
                                         *(os.path.join(ASSETS, r) for r in rigs + ['meshes/caravan.json', 'voice/band.json']))], sort_keys=True)

    def pieces(self, ticks, jobs, want):
        """[(frames to draw, {place in the piece: (tick, label)} for the contact sheet)] in the film's order."""
        out, k, takes = [], 0, self.tl['takes']
        start = None
        for i, t in enumerate(ticks):
            while k < len(takes) - 1 and t >= takes[k]['to']:
                k += 1
            if start is None or start[0] != k or t - start[1] >= self.LONG:
                start = (k, t)
                out.append(([], {}))
            if i in want:
                out[-1][1][len(out[-1][0])] = want[i]
            out[-1][0].append(jobs[i])
        return out

    def sig(self, dep):
        """What a mesh, a puppet's part or a mob is now."""
        if dep not in self.sigs:
            kind, name = dep
            if kind == 'mob':
                v = self.s.real[name].meta['sig'] if name in self.s.real else ''
            elif kind == 'part':
                q = self.s.parts[name] if name < len(self.s.parts) else None
                n, w, h = self.s.atlas.info[q[2]] if q else (0, 0, 0)
                v = hashlib.sha1(b''.join((q[0].tobytes(), q[1].tobytes(), self.s.atlas.data[n:n + w * h].tobytes(), repr((q[3].tolist(), q[4])).encode()))).hexdigest() if q else ''
            else:
                f = os.path.join(ASSETS, 'meshes', ('%s.json' if name == 'skyline' else 'finale_%s.json') % name)
                tex = os.path.join(ASSETS, json.load(open(f))['texture'].split(':')[1]) if os.path.exists(f) else ''
                v = file_sig(f, *sorted(glob.glob(tex[:-4] + '*.png')))
            self.sigs[dep] = v
        return self.sigs[dep]

    def key(self, jobs, want):
        """The piece's name: a hash of all it is drawn from but what self.used finds as it is drawn (kept beside it: fits)."""
        tl, fr, h = self.tl, self.tl['frames'], hashlib.sha1(self.same.encode())
        a, b, words = jobs[0] / 2, jobs[-1] / 2 + 1, set()
        for j in dict.fromkeys(jobs):
            k = max(0, min(fr.last, int(j / 2 // fr.chunk)))
            x, y = fr.index(k)[j]
            raw = fr.maps[k][x:y].rstrip(b',\r')
            h.update(raw)
            words.update(re.findall(rb'"key":"([^"]+)"', raw))
            h.update(self.s.poses.raw(j / 2) if self.s.poses else b'')
        near = [q for k in ('lines', 'said') for q in tl.get(k, ()) if a - 600 < q['at'] < b]
        keys = [w.decode() for w in sorted(words)] + [p + q['id'].replace('cast_', '') for q in near for p in ('speech.papon.boss2.', 'speech.papon.cast.', 'speech.papon.band.', 'speech.papon.finale.')]
        h.update(json.dumps([jobs, sorted(want.items()), near, [self.s.lang.get(k) for k in keys], [t for t in tl['takes'] if t['from'] < b and t['to'] > a]]).encode())
        return os.path.join(self.DIR, h.hexdigest()[:24])

    def fits(self, path):
        """Whether a kept piece shows its meshes, puppets and mobs as they are now."""
        try:
            deps = json.load(open(path + '.json'))
            return not self.fresh and os.path.exists(path + '.mp4') and all(self.sig((k, n)) == v for k, n, v in deps)
        except (OSError, ValueError):
            return False

    def draw(self, path, jobs, want):
        s, tmp = self.s, '%s.%d' % (path, os.getpid())
        s.used.clear()
        s.did.clear()
        enc = subprocess.Popen(['ffmpeg', '-y', '-loglevel', 'error', '-f', 'rawvideo', '-pix_fmt', 'rgb24', '-s', '%dx%d' % (s.W, s.H), '-framerate', str(self.fps), '-i', '-',
                                '-c:v', 'libx264', '-preset', 'veryfast', '-pix_fmt', 'yuv420p', '-crf', self.crf, '-threads', '1', '-f', 'mp4', tmp + '.mp4'], stdin=subprocess.PIPE)
        raw = None
        for i, j in enumerate(jobs):
            if i == 0 or j != jobs[i - 1]:       # the same frame again (Act IV has whole ticks only) is not drawn again
                img = s.frame(self.tl['frames'][j])
                raw = img.tobytes()
            enc.stdin.write(raw)
            if i in want:
                img.save('%s.%d.png' % (path, i), compress_level=1)
        enc.stdin.close()
        if enc.wait():
            raise RuntimeError('ffmpeg failed on ' + path)
        os.replace(tmp + '.mp4', path + '.mp4')
        with open(tmp + '.json', 'w') as f:
            json.dump([(k, n, self.sig((k, n))) for k, n in sorted(s.used, key=str)], f)
        os.replace(tmp + '.json', path + '.json')

    def tidy(self):
        """The longest unused go first, over KEEP bytes."""
        fs = sorted(((st.st_mtime, st.st_size, p) for p in glob.glob(os.path.join(self.DIR, '*')) for st in [os.stat(p)]), reverse=True)
        total = 0
        for _, size, p in fs:
            total += size
            if total > self.KEEP:
                os.remove(p)


_cuts = None


def _piece(q):
    _cuts.draw(*q)
    return len(q[1])


# ---------------------------------------------------------------- sound


MOD_JARS, MOD_SOUNDS = {}, os.path.join(OUT, 'modsounds')


def mod_sound(ns, event):
    """A pack mod's sound event's first file, out of its jar in libs/ (kept in build/finale/modsounds), or None."""
    if not MOD_JARS:
        for j in sorted(glob.glob(os.path.join(ROOT, 'libs', '*.jar'))):
            z = zipfile.ZipFile(j)
            for n in z.namelist():
                m = re.fullmatch(r'assets/([^/]+)/sounds\.json', n)
                if m:
                    MOD_JARS[m.group(1)] = z
    z = MOD_JARS.get(ns)
    ev = json.loads(z.read('assets/%s/sounds.json' % ns).decode('utf-8-sig')).get(event) if z else None
    if not ev:
        print('animatic: no sound %s:%s' % (ns, event))
        return None
    s = ev['sounds'][0]
    n = s if isinstance(s, str) else s['name']
    sns, path = n.split(':') if ':' in n else ('minecraft', n)
    if sns == 'minecraft':
        return None
    out = os.path.join(MOD_SOUNDS, sns, path + '.ogg')
    if not os.path.exists(out):
        os.makedirs(os.path.dirname(out), exist_ok=True)
        with open(out, 'wb') as f:
            f.write(MOD_JARS.get(sns, z).read('assets/%s/sounds/%s.ogg' % (sns, path)))
    return out


def event_sound(q):
    ns, name = q.split(':')
    return papon_event(name) if ns == 'papon' else vanilla_sound(name) if ns == 'minecraft' else mod_sound(ns, name)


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


def vanilla_file(name):
    """One of vanilla's sound files by its name, or None."""
    for idx in ('5.json', '5 2.json'):
        p = os.path.join(MC_ASSETS, 'indexes', idx)
        o = json.load(open(p))['objects'].get('minecraft/sounds/%s.ogg' % name.split(':')[-1]) if os.path.exists(p) else None
        if o:
            return os.path.join(MC_ASSETS, 'objects', o['hash'][:2], o['hash'])
    return None


def papon_sound(rel):
    return os.path.join(ASSETS, 'sounds', rel + '.ogg')


_EVENTS = None


def papon_event(name):
    """A papon sound event's file (its first sound in sounds.json)."""
    global _EVENTS
    if _EVENTS is None:
        with open(os.path.join(ASSETS, 'sounds.json')) as f:
            _EVENTS = json.load(f)
    ev = _EVENTS.get(name)
    if not ev:
        return papon_sound(name.replace('.', '/', 1))
    first = ev['sounds'][0]
    first = first['name'] if isinstance(first, dict) else first
    if first.startswith('minecraft:'):        # one of vanilla's own files, under a name of ours
        return vanilla_file(first)
    return papon_sound(first.split(':', 1)[1])


SR = 44100
VOICE = 1.6                                  # OfrendaScript.VOICE: how far his voice carries (x 16 blocks)


def decoded(path):
    """The file's samples, decoded once and kept (build/finale/cache/pcm, by its path, size and time), mapped rather than read."""
    st = os.stat(path)
    key = hashlib.sha1(('%s|%d|%d|%d' % (os.path.abspath(path), st.st_size, st.st_mtime_ns, SR)).encode()).hexdigest()
    f = os.path.join(OUT, 'cache', 'pcm', key + '.npy')
    if not os.path.exists(f):
        raw = subprocess.run(['ffmpeg', '-loglevel', 'error', '-i', path, '-af', 'aformat=sample_rates=%d:channel_layouts=stereo' % SR, '-f', 'f32le', '-'],
                             check=True, capture_output=True).stdout
        os.makedirs(os.path.dirname(f), exist_ok=True)
        tmp = '%s.%d.%d.npy' % (f[:-4], os.getpid(), threading.get_ident())
        np.save(tmp, np.frombuffer(raw, np.float32).reshape(-1, 2))
        os.replace(tmp, f)
    return np.load(f, mmap_mode='r')


def pcm(path, pitch=1.0):
    """A sound file as floats, stereo, 44.1 kHz, pitched as the game does (faster)."""
    y = decoded(path)
    if abs(pitch - 1) > 1e-3:
        at = np.arange(0, len(y) - 1, pitch)
        i = np.minimum(at.astype(int), len(y) - 2)
        y = y[i] + (y[i + 1] - y[i]) * (at - i)[:, None]
    return y


def audio(tl, t0, t1, out):
    """The scene's sound as OfrendaScript plays it: his lines from his mouth, the cues from whoever makes them (LINEAR attenuation
    over 16 blocks x the volume, panned by the camera), the night and the van's engine under it all, ducked under his voice."""
    import wave
    n = int((t1 - t0) / 20 * SR)
    mix = np.zeros((n, 2), np.float32)
    rate, frames = tl.get('rate', 20), Heard(tl)
    last = len(frames) - 1
    cache = {}

    def frame(t):
        return frames[max(0, min(last, round(t * rate / 20)))]

    def sound(path, pitch):
        if (path, pitch) not in cache:
            cache[path, pitch] = pcm(path, pitch) if path and os.path.exists(path) else None
            if cache[path, pitch] is None:
                print('  (no sound file: %s)' % path)
        return cache[path, pitch]

    def add(path, t, gain, pitch=1.0, pos=None, reach=1.0, film=False):
        if t >= t1 or path and os.path.exists(path) and t + len(decoded(path)) / SR * 20 / pitch < t0:
            return                           # not heard in this stretch
        y = sound(path, pitch)
        if y is None:
            return
        gains = np.array([1.0, 1.0])
        if pos is not None:                  # heard from where the camera is as it starts
            f = frame(t)
            eye, aim = np.array(f['eye']), np.array(f['aim'])
            d = np.array(pos, float) - eye
            dist = np.linalg.norm(d)
            # OfrendaScript.heard: Act II's cues are film sound, never further than FILM blocks off
            gain *= max(0.0, 1 - (min(dist, FILM) if film else dist) / (16 * max(1.0, reach)))
            r = np.cross((aim - eye) / np.linalg.norm(aim - eye), [0, 1, 0])
            side = float(d @ r / max(1e-3, np.linalg.norm(r)) / max(1.0, dist))
            gains = np.array([1 - 0.5 * max(0, side), 1 + 0.5 * min(0, side)])
        s0 = int((t - t0) / 20 * SR)
        a, b = max(0, s0), min(n, s0 + len(y))
        if b > a:
            mix[a:b] += (y[a - s0:b - s0] * gain * gains).astype(np.float32)

    ts = np.arange(t0, t1 + 1)

    def under(y, vol, shift, first):
        """y round and round (from sample `shift` on) at the volumes given a tick, from sample `first`: only where it is not silent."""
        on = np.flatnonzero(np.asarray(vol) > 0)
        if not len(on):
            return
        a, b = max(first, int((on[0] - 1) / 20 * SR)), min(n, int((on[-1] + 1) / 20 * SR) + 1)
        if b > a:
            i = np.arange(a, b)
            mix[a:b] += (y[(i + shift) % len(y)] * np.interp(i / SR * 20 + t0, ts, vol)[:, None]).astype(np.float32)

    def bed(path, start, k):                 # OfrendaScript's beds (CineSound.ramp): from its start, by the timeline's volume
        y = sound(path, 1.0)
        if y is None:
            return
        s0 = int((start - t0) / 20 * SR)
        under(y, [frame(t)['beds'][k][0] for t in ts], -s0, max(0, s0))

    def loop(path, env, pitch=1.0):          # env(frame's time) for every tick, played round and round
        y = sound(path, pitch)
        if y is None:
            return
        under(y, [env(t) for t in ts], int(t0 / 20 * SR), 0)

    def where(who, t):
        f = frame(t)
        if who == 'altar':
            return np.add(tl['anchors']['altar'], [0, 1, 2.5])
        if who == 'ghost':
            return np.add(f['ghost']['at'], [0, 1.6, 0])
        if who == 'van':
            return np.add(f['van']['at'], [0, 1, 0])
        if who == 'radio':
            return np.add(f['van']['at'], [0, 1.6, 1.8])
        if who == 'field':
            return np.add(f['van']['at'], [-18, 6, 8])
        if who == 'bandonly':                # behind the BAND ONLY door (Room.DOOR_BAND)
            return np.array([34.9, 81.5, 591.0])
        if who == 'window':
            return np.array([26.0, 83.0, 567.0])
        if who.startswith('wisp:'):
            w = next((w for w in f.get('puppets', ()) if w['who'] == who), None)
            return np.array(w['at']) if w else np.add(f['eye'], np.subtract(f['aim'], f['eye']) * 0.5)
        if who.startswith('player:'):
            w = next((w for w in f.get('puppets', ()) if w['who'] == who[7:]), None)
            return np.add(w['at'], [0, 1.6, 0]) if w else np.array([13.5, 82, 603])
        if who == 'venue':
            return np.add(tl['anchors'].get('venue', [13.5, 80, 566]), [0, 2, -8])
        if who.startswith('rope:') and who[5:] in (f.get('rope') or {}):
            r = f['rope'][who[5:]]
            return np.add(r['at'], [0, tl['cast'][who[5:]]['h'] * r['size'] * 0.8, 0])
        if who == 'stage':
            return np.add(f['eye'], 0.6 * (np.array([13.5, f['eye'][1], 603.0]) - np.array(f['eye'])))
        if who == 'lever':
            return np.add(f['eye'], 0.6 * (np.array([30.9, f['eye'][1], 605.0]) - np.array(f['eye'])))
        if who == 'doors':
            return [13.5, 82, 566]
        if who in f.get('road', {}):
            r = f['road'][who]
            return np.add(r.get('at', r.get('wrist')), [0, 0.7, 0])
        return np.add(f['mourners'][who]['at'], [0, 0.7, 0])

    c = tl['cues']
    loop(papon_sound('finale/night'), lambda t: 0.6 * frame(t)['night'] * frame(t)['bed'])
    off = lambda t: 1 - np.clip((t - c['fade_out'] + 20) / 66, 0, 1)  # noqa: E731
    road = c.get('road', 1e9)
    loop(papon_sound('caravan/drive'), lambda t: 0.5 * np.clip((t - c['drive']) / 6, 0, 1) * off(t) * (1 - np.clip((t - road + 6) / 10, 0, 1)))
    for k, b in enumerate(tl.get('beds', [])):
        bed(event_sound(b['sound']), b['from'], k)
    for q in tl['sounds']:
        if q['at'] >= t1 or q['at'] < t0 - 6000:
            continue
        add(event_sound(q['sound']), q['at'],
            min(1, q['volume'] * frame(q['at'])['duck']), q['pitch'], where(q['who'], q['at']), q['volume'], q['at'] >= road)
    add(papon_sound('caravan/door_open'), c['door'], 1.0, 1.0, where('van', c['door']))
    add(papon_sound('caravan/door_close'), c['door_close'], 1.0, 1.0, where('van', c['door_close']))
    add(papon_sound('caravan/start'), c['start'], 1.0, 1.0, where('van', c['start']))
    for ln in tl['lines']:
        if ln['at'] >= road:                  # OfrendaScript.say: on the road his lines are dialogue, not by distance (ROAD_VOICE)
            add(papon_sound('voice/boss2/' + ln['id']), ln['at'], ROAD_VOICE)
        else:
            add(papon_sound('voice/boss2/' + ln['id']), ln['at'], 1.0, 1.0, where('ghost', ln['at']), VOICE)
    for ln in tl.get('said', ()):              # Act III's others (OfrendaScript.say): dialogue, as his
        cast = ln['id'].startswith('cast_')      # Act IV's bosses in their own recorded voices (Ofrenda.Said.sound)
        add(papon_sound(('voice/cast/' + ln['id'][5:]) if cast else ('voice/band/' + ln['id'])), ln['at'], SAID_VOICE)
    with wave.open(out, 'wb') as w:
        w.setnchannels(2)
        w.setsampwidth(2)
        w.setframerate(SR)
        w.writeframes((np.tanh(mix * 0.9) / np.tanh(0.9) * 32000).clip(-32767, 32767).astype('<i2').tobytes())


# ---------------------------------------------------------------- the contact sheet


def sheet_ticks(tl, t0, t1):
    """The moments on the contact sheet: the middle of every take, the middle of every line."""
    picks = [((max(k['from'], t0) + min(k['to'], t1)) // 2, k['name']) for k in tl['takes'] if max(k['from'], t0) < min(k['to'], t1)]
    picks += [(ln['at'] + ln['ticks'] // 2, ln['id'].replace('finale_', '"') + '"') for ln in tl['lines']
              if t0 <= ln['at'] + ln['ticks'] // 2 < t1]
    return sorted(picks)


def sheet(frames, out, W, H, cols=5):
    """(tick, label, picture) side by side."""
    tw, th = W, H
    while tw > 400:
        tw, th = tw // 2, th // 2
    rows = (len(frames) + cols - 1) // cols
    img = Image.new('RGB', (cols * tw, rows * (th + 14)), (20, 20, 20))
    d = ImageDraw.Draw(img)
    for n, (t, label, pic) in enumerate(frames):
        x, y = (n % cols) * tw, (n // cols) * (th + 14)
        img.paste(pic.resize((tw, th), Image.BOX), (x, y + 14))
        d.text((x + 3, y + 1), '%s  t%g' % (label, t), fill=(230, 230, 230))
    img.save(out)


def main():
    global _scene
    ap = argparse.ArgumentParser()
    ap.add_argument('--fps', type=int, default=40, help='20 or 40 (the timeline has every half tick); --draft 10')
    ap.add_argument('--size', default='1280x720')
    ap.add_argument('--from', dest='t0', type=float, default=0)
    ap.add_argument('--to', dest='t1', type=float, default=None)
    ap.add_argument('--jobs', type=int, default=max(1, (os.cpu_count() or 2) - 1))
    ap.add_argument('--no-audio', action='store_true')
    ap.add_argument('--crf', default='19', help='the picture\'s quality: 19 fine, 26 a third of the size (to send)')
    ap.add_argument('--sound-for', default=None, help='no drawing: mix the sound of --from/--to (or --take) again and put it on this silent picture')
    ap.add_argument('--no-video', action='store_true')
    ap.add_argument('--no-aa', action='store_true', help='no 2x2 supersampling (about 2x faster)')
    ap.add_argument('--clean', action='store_true', help='no tick, take and size written in the corner')
    ap.add_argument('--frame', default=None, help='these ticks (comma list) to build/finale/frame_<t>.png, and stop')
    ap.add_argument('--strip', default=None, help='these ticks (comma list, or a-b:step) in one picture, build/finale/strip.png, and stop')
    ap.add_argument('--draft', action='store_true', help='10 fps at 480x270 without supersampling, for checking timing')
    ap.add_argument('--take', default=None, help='only these takes (first to last of a comma list), e.g. --take rise,scream')
    ap.add_argument('--line', default=None, help='only around this line of his (a second before, a second after)')
    ap.add_argument('--out', default=None, help='the mp4 (default build/finale/act1_animatic.mp4)')
    ap.add_argument('--cam', default=None, help='try a camera without touching the Java: "EYE>TARGET[@FOV]" over the frames picked (--frame, '
                    '--strip, --take...), EYE and TARGET x,y,z or a mark (ghost, rope:<name>, van, skyline; +dx,dy,dz after it); prints the '
                    'OfrendaCamera line for it')
    ap.add_argument('--fresh', action='store_true', help='draw every piece again, whatever is kept in build/finale/cache/cuts')
    ap.add_argument('--clip', default=None, help='his clip on its own: these clips (comma list) in a strip of poses from three sides, '
                    'build/finale/clip_<name>.png, and stop')
    ap.add_argument('--poses', type=int, default=8, help='--clip: how many moments of it')
    a = ap.parse_args()
    if a.draft:
        a.fps, a.size, a.no_aa = 10, '480x270', True
    W, H = (int(v) for v in a.size.split('x'))
    t_start = time.time()
    tl = load_timeline()
    take_look(tl)
    rate = tl.get('rate', 20)
    if a.take:
        names = a.take.split(',')
        ks = [k for k in tl['takes'] if k['name'] in names]
        if not ks:
            sys.exit('no take named ' + a.take + ': ' + ', '.join(k['name'] for k in tl['takes']))
        a.t0, a.t1 = min(k['from'] for k in ks), max(k['to'] for k in ks)
    if a.line:
        ln = next(k for k in tl['lines'] if k['id'] in (a.line, 'finale_' + a.line))
        a.t0, a.t1 = max(0, ln['at'] - 20), min(tl['end'], ln['at'] + ln['ticks'] + 20)
    if a.sound_for:                          # needs no picture: before anything is loaded to draw
        wav, mp4 = os.path.join(OUT, 'act1_audio.wav'), a.out or os.path.join(OUT, 'act1_animatic.mp4')
        audio(tl, a.t0, a.t1 if a.t1 is not None else tl['end'], wav)
        subprocess.run(['ffmpeg', '-y', '-loglevel', 'error', '-i', a.sound_for, '-i', wav, '-c:v', 'copy', '-c:a', 'aac', '-b:a', '160k', '-shortest', '-movflags', '+faststart', mp4], check=True)
        print(mp4, '%.0f s' % (time.time() - t_start))
        return
    _scene = Scene(tl, W, H, 1 if a.no_aa else 2, a.clean)
    at = lambda t: tl['frames'][min(len(tl['frames']) - 1, int(round(t * rate / 20)))]  # noqa: E731
    if a.clip:
        for name in a.clip.split(','):
            print(clip_sheet(_scene, tl, name, a.poses, W, H))
        return
    if a.cam:
        at = camera_override(at, a.cam)
    if a.frame:
        for t in a.frame.split(','):
            p = os.path.join(OUT, 'frame_%s.png' % t)
            _scene.frame(at(float(t))).save(p)
            print(p)
        return
    if a.strip:
        if ':' in a.strip:
            rng, step = a.strip.split(':')
            lo, hi = (float(v) for v in rng.split('-'))
            ts = list(np.arange(lo, hi + 1e-6, float(step)))
        else:
            ts = [float(t) for t in a.strip.split(',')]
        _tries[:] = [at(t) for t in ts] if a.cam else [at(ts[0])]
        gc.freeze()
        with mp.get_context('fork').Pool(min(a.jobs, len(ts))) as pool:
            raws = pool.map(_try, range(len(ts)), chunksize=1) if a.cam else pool.map(_render, [min(len(tl['frames']) - 1, int(round(t * rate / 20))) for t in ts], chunksize=1)
        sheet([(t, '', Image.frombytes('RGB', (W, H), raw)) for t, raw in zip(ts, raws)], os.path.join(OUT, 'strip.png'), W, H, min(4, len(ts)))
        print(os.path.join(OUT, 'strip.png'))
        return
    t1 = a.t1 if a.t1 is not None else tl['end']
    picks = sheet_ticks(tl, a.t0, t1)
    step = 20 / a.fps
    ticks = [a.t0 + i * step for i in range(int((t1 - a.t0) / step))]
    want = {min(range(len(ticks)), key=lambda i: abs(ticks[i] - t)): (t, label) for t, label in picks} if ticks else {}
    wav, mp4 = os.path.join(OUT, 'act1_audio.wav'), a.out or os.path.join(OUT, 'act1_animatic.mp4')
    silent = os.path.join(OUT, 'act1_silent.mp4')
    fr = tl['frames']
    jobs = [min(len(fr) - 1, int(round(t * rate / 20))) for t in ticks]
    global _cuts
    jobs = [fr.find(j) for j in jobs]
    _cuts = Cuts(_scene, tl, a.fps, a.crf, a.fresh)
    cuts = [(_cuts.key(j, w), j, w) for j, w in _cuts.pieces(ticks, jobs, want)]
    todo = [q for q in cuts if not _cuts.fits(q[0])]
    # the longest first, so no worker is left with one at the end
    todo.sort(key=lambda q: -len(q[1]))
    print('%d frames (%dx%d, %d fps) in %d pieces: %d frames in %d to draw, on %d workers' % (
        len(ticks), W, H, a.fps, len(cuts), sum(len(q[1]) for q in todo), len(todo), a.jobs), flush=True)
    if todo:
        _scene.frame(fr[todo[0][1][0]])      # compiled before the workers are forked from this process
    mixing = None
    if not a.no_audio:
        mixing = mp.get_context('fork').Process(target=audio, args=(tl, a.t0, t1, wav))
        mixing.start()
    if todo:
        gc.collect()
        gc.freeze()                          # the workers share the scene's memory: the collector would copy it into each
        with mp.get_context('fork').Pool(min(a.jobs, len(todo))) as pool:
            for _ in pool.imap_unordered(_piece, todo):
                pass
    shots = []
    for path, _, w in cuts:
        shots += [(*w[i], Image.open('%s.%d.png' % (path, i)).convert('RGB')) for i in sorted(w)]
        for f in (path + '.mp4', path + '.json', *('%s.%d.png' % (path, i) for i in w)):
            os.utime(f)
    sheet(shots, os.path.join(OUT, 'act1_sheet.png'), W, H)
    if not a.no_video:
        lst = os.path.join(OUT, 'cache', 'cuts.%d.txt' % os.getpid())
        with open(lst, 'w') as f:
            f.writelines("file 'cuts/%s.mp4'\n" % os.path.basename(q[0]) for q in cuts)
        subprocess.run(['ffmpeg', '-y', '-loglevel', 'error', '-f', 'concat', '-i', lst, '-c', 'copy', silent], check=True)
        os.remove(lst)
    if mixing:
        mixing.join()
        if mixing.exitcode:
            raise SystemExit('the sound failed (above)')
    if not a.no_video:
        if a.no_audio:
            os.replace(silent, mp4)
        else:
            subprocess.run(['ffmpeg', '-y', '-loglevel', 'error', '-i', silent, '-i', wav, '-c:v', 'copy', '-c:a', 'aac', '-b:a', '192k',
                            '-shortest', '-movflags', '+faststart', mp4], check=True)
            os.remove(silent)
        print(mp4)
    print(os.path.join(OUT, 'act1_sheet.png'))
    _cuts.tidy()
    print('%.0f s' % (time.time() - t_start))


if __name__ == '__main__':
    main()
