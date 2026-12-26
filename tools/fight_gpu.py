#!/usr/bin/env python3.11
"""The simulator's pictures drawn by the GPU (2026-12-25: tools/metal/draw.swift and draw.metal, Apple's Metal; nothing to install, swiftc builds it once).

tools/fight_draw.py works out what is in a picture as it always did, and its canvas here writes it down in a file shared with a drawer of the worker's own; the drawer fills it,
grades it, brings it down to size, and the bytes are there. FIGHT_DRAW=cpu (or --cpu) draws the old way: finale_raster.py, the same picture to a level or two."""
import json
import os
import subprocess
import sys

import numpy as np

import finale_animatic as F
import finale_raster as R

ROOT = F.ROOT
HOME = os.path.join(ROOT, 'build/fight/metal')
SRC = [os.path.join(ROOT, 'tools/metal', f) for f in ('draw.swift', 'draw.metal')]
MOST, GLOWS, MANY = 500000, 60000, 12000                                   # quads, glows, fans to a picture


def there():
    """Whether it can be drawn so here; the drawer built if it has changed."""
    exe = os.path.join(HOME, 'drawer')
    if sys.platform != 'darwin' or os.environ.get('FIGHT_DRAW') == 'cpu':
        return False
    if not os.path.exists(exe) or os.path.getmtime(exe) < os.path.getmtime(SRC[0]):
        os.makedirs(HOME, exist_ok=True)
        try:
            subprocess.run(['swiftc', '-O', '-o', exe, SRC[0]], check=True, capture_output=True, text=True)
        except (OSError, subprocess.CalledProcessError) as e:
            print('no GPU drawer (%s): drawn on the processor' % (getattr(e, 'stderr', '') or e))
            return False
    return True


def stock(k):
    """What never changes in a run, for every drawer: the textures, the sets with the light at each corner, the blood on the glass."""
    put = lambda n, a: np.ascontiguousarray(a).tofile(os.path.join(HOME, n))
    for f in os.listdir(HOME):
        if f.endswith('.bin'):
            os.remove(os.path.join(HOME, f))
    put('atlas.bin', np.rint(np.clip(k.atlas.data, 0, 1) * 255).astype(np.uint8))
    put('table.bin', k.atlas.table.astype(np.int32))
    lens = getattr(k, 'lens', np.zeros((1, 1, 4), np.float32))
    put('lens.bin', np.rint(lens * 255).astype(np.uint8))
    json.dump({'lens': [lens.shape[1], lens.shape[0]]}, open(os.path.join(HOME, 'info.json'), 'w'))
    for name, s in k.sets.items():
        put('set_%s_v.bin' % name, np.concatenate([s.P, s.UV, s.L, s.S], -1).astype(np.float32))
        q = np.zeros((len(s.P), 8), np.float32)
        q[:, :4] = s.W
        q[:, 4:5].view(np.uint32)[:, 0] = s.T
        put('set_%s_q.bin' % name, q)


class Drawer:
    """One of them, and the file it shares with this worker."""

    def __init__(self, W, H, out):
        self.W, self.H, self.out = W, H, out
        at, self.at = 0, {}
        for n, size in (('frame', 256), ('to', out * (H * out // W) * 3), ('glows', GLOWS * 32), ('many', MANY * 64), ('P', MOST * 48), ('UV', MOST * 32), ('C', MOST * 64), ('T', MOST * 4)):
            self.at[n] = at
            at += (size + 16383) // 16384 * 16384
        path = os.path.join(HOME, 'own_%d_%d' % (os.getpid(), W))
        with open(path, 'wb') as f:
            f.truncate(at)
        m = np.memmap(path, np.uint8, 'r+')
        part = lambda n, t, shape: np.frombuffer(m, t, int(np.prod(shape)), self.at[n]).reshape(shape)
        self.frame, self.bytes = part('frame', '<f4', (64,)), part('to', np.uint8, (H * out // W, out, 3))
        self.glows, self.many = part('glows', '<f4', (GLOWS, 8)), part('many', '<f4', (MANY, 16))
        self.P, self.UV, self.C, self.T = part('P', '<f4', (MOST, 4, 3)), part('UV', '<f4', (MOST, 4, 2)), part('C', '<f4', (MOST, 4, 4)), part('T', '<u4', (MOST,))
        self.p = subprocess.Popen([os.path.join(HOME, 'drawer'), SRC[1], HOME, path, str(at), str(W), str(H), str(out)], stdin=subprocess.PIPE, stdout=subprocess.PIPE, text=True)
        said = self.p.stdout.readline()
        os.remove(path)
        if not said.startswith('ready'):
            raise RuntimeError('the drawer did not start: ' + said)

    def draw(self, job):
        self.p.stdin.write(json.dumps(job, default=float) + '\n')
        self.p.stdin.flush()
        said = self.p.stdout.readline().split()
        if not said or said[0] != 'ok':
            raise RuntimeError('the drawer is gone')
        return [int(v) for v in said[1:]]


_drawers = {}


class Canvas(F.Canvas):
    """fight_draw.Canvas, written down and not drawn."""

    def __init__(self, W, H, eye, aim, fov, roll, atlas, out):
        super().__init__(W, H, eye, aim, fov, roll, atlas)
        self.color = self.depth = None                                       # (nobody has them here)
        if (W, H) not in _drawers:
            _drawers[W, H] = Drawer(W, H, out)
        self.d, self.do, self.n, self.g, self.m = _drawers[W, H], [], 0, 0, 0

    def _quads(self, P, UV, tid, rgb, mode, alpha):
        a, z, d = self.n, self.n + len(P), self.d
        if z > MOST:
            raise RuntimeError('more than %d quads in a picture (fight_gpu.MOST)' % MOST)
        d.P[a:z], d.UV[a:z] = P, UV
        d.C[a:z, :, :3] = rgb if np.ndim(rgb) == 3 else np.asarray(rgb)[..., None, :]
        d.C[a:z, :, 3] = alpha
        d.T[a:z] = np.asarray(tid) | np.asarray(mode) << 24
        self.n = z
        return a, z

    def quads(self, P, UV, tid, rgb, mode=R.OPAQUE, alpha=1.0):
        if not len(P) or len(P) > 64 and R.unseen(R.box_of(np.ascontiguousarray(P, float)), self.cam, self.wall, self.W, self.H):
            return
        a, z = self._quads(P, UV, tid, rgb, mode, alpha)
        if self.do and self.do[-1][0] == 'quads' and self.do[-1][6] == a:   # (one run of them)
            self.do[-1][5] += z - a
            self.do[-1][6] = z
        else:
            self.do.append(['quads', *self._at(a), z - a, z])

    def _at(self, a):
        t = self.d.at
        return [t['P'] + a * 48, t['UV'] + a * 32, t['C'] + a * 64, t['T'] + a * 4]

    def stands(self, P, UV, tid, tint, turn, at, light, shaded=True):
        if not len(P) or not len(at):
            return
        a, z = self._quads(P, UV, tid, tint, R.OPAQUE, 1.0)
        i, j = self.m, self.m + len(at)
        m = self.d.many[i:j]
        m[:, :12].reshape(-1, 3, 4)[..., :3] = turn
        m[:, [3, 7, 11]] = at
        m[:, 12:15], m[:, 15] = light, shaded
        self.m = j
        self.do.append(['many', *self._at(a), z - a, self.d.at['many'] + i * 64, j - i])

    def set(self, s, light, now):
        runs = []
        for a, z, box in s.chunks:
            if self.unseen(box):
                continue
            if runs and runs[-2] + runs[-1] == a:
                runs[-1] += z - a
            else:
                runs += [int(a), int(z - a)]
        self.light = light
        self.do.append(['set', s.key, now, runs])

    def glows(self, at, r, rgb, alpha):
        i, j = self.g, self.g + len(at)
        if j > GLOWS:
            raise RuntimeError('more than %d glows in a picture (fight_gpu.GLOWS)' % GLOWS)
        g = self.d.glows[i:j]
        g[:, :3], g[:, 3], g[:, 4:7], g[:, 7] = at, r, rgb, alpha
        self.g = j
        self.do.append(['glows', self.d.at['glows'] + i * 32, j - i])

    def gradient(self, low, top): self.do.append(['whole', 0, 0, *low, *top])
    def mix(self, rgb, n): self.do.append(['whole', 1, float(n), *rgb])
    def far(self): self.do.append(['whole', 2])
    def mark(self, what): self.do.append(['whole', {'before': 3, 'him': 4, 'over': 5}[what]])

    def finish(self, pic, black=False):
        """The picture at its own size, and what blocked() counts."""
        fr, f, light = pic.fr, self.d.frame, pic.light
        n = fr.get('night', 0)
        rgb = lambda v: [((v >> s) & 255) / 255 for s in (16, 8, 0)]
        f[:] = 0
        f[0:3], f[4:7], f[8:11], f[12:15], f[15] = self.eye, self.r, self.u, self.f, self.focal
        f[16:19] = self.W, self.H, pic.BAR
        w = f.view('<i4')
        w[19] = black
        f[20:23], f[23] = light.sun, light.n
        w[24], w[25], f[26], f[27] = light.crimson, light.dead, light.fires, light.cold
        fog, colour, rate = pic.fog()
        f[28:31], f[31], f[32], w[34] = colour, fog, rate, 'year' in fr
        if 'year' in fr:
            a, b, x, y, slope, turned = pic.year_line()
            f[36:39], f[40:43], f[44:48], w[35] = a, b, (x, y, slope, 0.024 * self.W), turned
        blur = fr['blur'] * self.H / 400 if fr['blur'] > 0.05 else 0
        f[48:52] = fr['bokeh'], fr['focus'], blur, fr['dim']
        f[52:55], f[55] = rgb(fr['tintColor']), max(0, fr['tint'])
        f[56:59], f[59] = rgb(fr['vignetteColor']), max(0, fr['vignette'])
        f[60], f[61], f[62], w[63] = fr['flash'], fr.get('lens') or 0, 1.3 if 'him' in fr['show'] else 0.6, self.d.out
        self.cost = self.d.draw({'at': self.d.at['frame'], 'to': self.d.at['to'], 'do': self.do, 'black': black, 'bokeh': bool(fr['bokeh'] > 0.02), 'blur': float(blur)})
        return self.d.bytes.copy(), self.cost[:4]
