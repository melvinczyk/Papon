"""The finale animatic's rasteriser (tools/finale_animatic.py), compiled with numba: whole batches of textured quads at once over
one flat atlas, perspective-correct, near-clipped, cutout / see-through / additive; the ground, the sky and the fog per pixel.
First use compiles (~20 s, cached next to this file in __pycache__)."""
import math

import numpy as np
from numba import njit

NEAR = 0.05
OPAQUE, BLEND, BLENDZ, ADD = 0, 1, 2, 3


class Atlas:
    """Every texture end to end in one array: (offset, width, height) per texture id."""

    def __init__(self):
        self.parts, self.info, self.ids, self.n = [], [], {}, 0

    def add(self, key, tex):
        if key not in self.ids:
            self.ids[key] = len(self.info)
            self.info.append((self.n, tex.shape[1], tex.shape[0]))
            self.parts.append(np.ascontiguousarray(tex, np.float32).reshape(-1, 4))
            self.n += tex.shape[0] * tex.shape[1]
        return self.ids[key]

    def bake(self):
        self.data = np.concatenate(self.parts)
        self.table = np.array(self.info, np.int64)


@njit(cache=True, fastmath=True)
def span(a0, b0, a1, b1, lo, hi):
    """The pixels of a row where two barycentric weights (a * gx + b, gx from the left) can both be inside, a pixel to spare each side."""
    x0, x1 = float(lo), float(hi)
    for a, b in ((a0, b0), (a1, b1)):
        if a > 1e-12:
            x0 = max(x0, (-1e-6 - b) / a - 1.5)
        elif a < -1e-12:
            x1 = min(x1, (-1e-6 - b) / a + 1.5)
    return x0, x1


@njit(cache=True, fastmath=True, inline='always')
def polygon(pc, pa, q, qa, md, off, tw, th, data, focal, color, depth):
    """One quad in the camera's space (q: x y z u v r g b a corner, qa: its alphas): clipped at NEAR, thrown on the picture, filled."""
    H, W = depth.shape
    n_in = 0
    for k in range(4):
        if q[k, 2] > NEAR:
            n_in += 1
    if n_in == 0:
        return
    n = 0
    if n_in == 4:
        for k in range(4):
            for c in range(8):
                pc[k, c] = q[k, c]
            pa[k] = qa[k]
        n = 4
    else:
        for k in range(4):
            j = (k + 1) % 4
            a_in, b_in = q[k, 2] > NEAR, q[j, 2] > NEAR
            if a_in:
                for c in range(8):
                    pc[n, c] = q[k, c]
                pa[n] = qa[k]
                n += 1
            if a_in != b_in:
                f = (NEAR - q[k, 2]) / (q[j, 2] - q[k, 2])
                for c in range(8):
                    pc[n, c] = q[k, c] + (q[j, c] - q[k, c]) * f
                pa[n] = qa[k] + (qa[j] - qa[k]) * f
                n += 1
    x_min = y_min = 1e30
    x_max = y_max = -1e30
    for k in range(n):
        z = pc[k, 2]
        x, y = W / 2 + focal * pc[k, 0] / z, H / 2 - focal * pc[k, 1] / z
        pc[k, 0], pc[k, 1], pc[k, 2] = x, y, 1 / z
        x_min, x_max, y_min, y_max = min(x_min, x), max(x_max, x), min(y_min, y), max(y_max, y)
    if x_max < 0 or x_min >= W or y_max < 0 or y_min >= H:
        return
    for k in range(1, n - 1):
        x0, y0, w0 = pc[0, 0], pc[0, 1], pc[0, 2]
        x1, y1, w1 = pc[k, 0], pc[k, 1], pc[k, 2]
        x2, y2, w2 = pc[k + 1, 0], pc[k + 1, 1], pc[k + 1, 2]
        d = (y1 - y2) * (x0 - x2) + (x2 - x1) * (y0 - y2)
        if abs(d) < 1e-9:
            continue
        ax, bx = int(max(0, math.floor(min(x0, x1, x2)))), int(min(W - 1, math.ceil(max(x0, x1, x2))))
        ay, by = int(max(0, math.floor(min(y0, y1, y2)))), int(min(H - 1, math.ceil(max(y0, y1, y2))))
        wide = bx - ax > 5
        for yy in range(ay, by + 1):
            gy = yy + 0.5 - y2
            xa, xb = ax, bx
            if wide:
                # only the stretch of the row the triangle can be in: the three weights are straight lines along it
                s0, t0 = (y1 - y2) / d, (x2 - x1) * gy / d
                s1, t1 = (y2 - y0) / d, (x0 - x2) * gy / d
                g = 0.5 - x2
                f0, f1 = span(s0, t0 + s0 * g, s1, t1 + s1 * g, ax, bx)
                f0, f1 = span(-s0 - s1, 1 - t0 - t1 - (s0 + s1) * g, 0.0, 0.0, f0, f1) if f0 <= f1 else (f0, f1)
                if f0 > f1:
                    continue
                xa, xb = max(ax, int(f0)), min(bx, int(f1) + 1)
            for xx in range(xa, xb + 1):
                gx = xx + 0.5 - x2
                l0 = ((y1 - y2) * gx + (x2 - x1) * gy) / d
                if l0 < -1e-6:
                    continue
                l1 = ((y2 - y0) * gx + (x0 - x2) * gy) / d
                if l1 < -1e-6:
                    continue
                l2 = 1 - l0 - l1
                if l2 < -1e-6:
                    continue
                a0, a1, a2 = l0 * w0, l1 * w1, l2 * w2
                z = a0 + a1 + a2
                if z * depth[yy, xx] < 0.999:          # well behind what is there: no need of the exact depth
                    continue
                z = 1 / z
                if z >= depth[yy, xx] * 0.99999:       # the far side of a flat plane never fights its near side
                    continue
                a0, a1, a2 = a0 * z, a1 * z, a2 * z
                u = int(math.floor(a0 * pc[0, 3] + a1 * pc[k, 3] + a2 * pc[k + 1, 3]))
                if u < 0 or u >= tw:
                    u %= tw
                v = int(math.floor(a0 * pc[0, 4] + a1 * pc[k, 4] + a2 * pc[k + 1, 4]))
                v = 0 if v < 0 else th - 1 if v >= th else v
                o = off + v * tw + u
                ta = data[o, 3]
                if md == OPAQUE:
                    if ta <= 0.1:
                        continue
                    for c in range(3):
                        color[yy, xx, c] = data[o, c] * (a0 * pc[0, 5 + c] + a1 * pc[k, 5 + c] + a2 * pc[k + 1, 5 + c])
                    depth[yy, xx] = z
                    continue
                al = ta * (a0 * pa[0] + a1 * pa[k] + a2 * pa[k + 1])
                if al <= 0.004:
                    continue
                for c in range(3):
                    s = data[o, c] * (a0 * pc[0, 5 + c] + a1 * pc[k, 5 + c] + a2 * pc[k + 1, 5 + c])
                    if md == ADD:
                        color[yy, xx, c] = min(1.0, color[yy, xx, c] + s * al)
                    else:
                        color[yy, xx, c] = color[yy, xx, c] * (1 - al) + s * al
                if md == BLENDZ:
                    depth[yy, xx] = z


# a camera is one flat array: eye, right, up, forward, focal (Canvas.cam)
@njit(cache=True, fastmath=True, inline='always')
def eyed(q, k, x, y, z, cam):
    dx, dy, dz = x - cam[0], y - cam[1], z - cam[2]
    q[k, 0] = dx * cam[3] + dy * cam[4] + dz * cam[5]
    q[k, 1] = dx * cam[6] + dy * cam[7] + dz * cam[8]
    q[k, 2] = dx * cam[9] + dy * cam[10] + dz * cam[11]


@njit(cache=True, fastmath=True)
def quads(P, UV, tid, rgb, mode, alpha, data, table, eye, cr, cu, cf, focal, color, depth):
    """P n,4,3 world; UV n,4,2 texels; tid n; rgb n,4,3 (per corner); alpha n,4."""
    pc, pa = np.empty((8, 8), np.float64), np.empty(8, np.float64)         # x y z u v r g b  (+ alpha)
    q, qa = np.empty((4, 8), np.float64), np.empty(4, np.float64)
    cam = np.empty(13)
    cam[:3], cam[3:6], cam[6:9], cam[9:12], cam[12] = eye, cr, cu, cf, focal
    for i in range(P.shape[0]):
        for k in range(4):
            eyed(q, k, P[i, k, 0], P[i, k, 1], P[i, k, 2], cam)
            q[k, 3], q[k, 4] = UV[i, k, 0], UV[i, k, 1]
            q[k, 5], q[k, 6], q[k, 7] = rgb[i, k, 0], rgb[i, k, 1], rgb[i, k, 2]
            qa[k] = alpha[i, k]
        polygon(pc, pa, q, qa, mode[i], table[tid[i], 0], table[tid[i], 1], table[tid[i], 2], data, focal, color, depth)


RUN = 32                                      # the set's quads are looked at in runs of this many (neighbours in space)
TILE = 8                                      # and what is hidden behind its walls, in squares of this many pixels
BEHIND = 1.001                                # this much farther than a wall is surely behind it (ties in depth keep their order)


@njit(cache=True)
def runs(P):
    """The box round every RUN quads."""
    n = (P.shape[0] + RUN - 1) // RUN
    out = np.empty((n, 6))
    for i in range(n):
        for r in range(3):
            lo, hi = 1e30, -1e30
            for j in range(i * RUN, min(P.shape[0], (i + 1) * RUN)):
                for k in range(4):
                    lo, hi = min(lo, P[j, k, r]), max(hi, P[j, k, r])
            out[i, r], out[i, 3 + r] = lo, hi
    return out


@njit(cache=True)
def faces_away(q, cam):
    ax, ay, az = q[1, 0] - q[0, 0], q[1, 1] - q[0, 1], q[1, 2] - q[0, 2]
    bx, by, bz = q[3, 0] - q[0, 0], q[3, 1] - q[0, 1], q[3, 2] - q[0, 2]
    nx, ny, nz = ay * bz - az * by, az * bx - ax * bz, ax * by - ay * bx
    # corners run along u then down v: this normal points into the block
    return nx * (cam[0] - q[0, 0]) + ny * (cam[1] - q[0, 1]) + nz * (cam[2] - q[0, 2]) > 1e-6


@njit(cache=True, fastmath=True)
def walls(O, cam, W, H):
    """How far the picture is surely closed off: the set's solid faces (O: merged into large rectangles) drawn as 1 / depth alone, then the
    least of it in every TILE x TILE square (0: open)."""
    near = np.zeros((H, W), np.float32)
    focal, p, q, c = cam[12], np.empty((5, 3)), np.empty((4, 3)), np.empty((8, 3))
    for i in range(O.shape[0]):
        if faces_away(O[i], cam):
            continue
        n = 0
        for k in range(4):
            dx, dy, dz = O[i, k, 0] - cam[0], O[i, k, 1] - cam[1], O[i, k, 2] - cam[2]
            q[k, 0] = dx * cam[3] + dy * cam[4] + dz * cam[5]
            q[k, 1] = dx * cam[6] + dy * cam[7] + dz * cam[8]
            q[k, 2] = dx * cam[9] + dy * cam[10] + dz * cam[11]
        for k in range(4):
            j = (k + 1) % 4
            a, b = q[k, 2] > NEAR, q[j, 2] > NEAR
            if a:
                p[n] = q[k]
                n += 1
            if a != b:
                f = (NEAR - q[k, 2]) / (q[j, 2] - q[k, 2])
                p[n] = q[k] + (q[j] - q[k]) * f
                n += 1
        if n < 3:
            continue
        lo, hi, x_min, x_max = 1e30, -1e30, 1e30, -1e30
        for k in range(n):
            z = 1 / p[k, 2]
            c[k, 0], c[k, 1], c[k, 2] = W / 2 + focal * p[k, 0] * z, H / 2 - focal * p[k, 1] * z, z
            lo, hi, x_min, x_max = min(lo, c[k, 1]), max(hi, c[k, 1]), min(x_min, c[k, 0]), max(x_max, c[k, 0])
        if hi < 0 or lo >= H or x_max < 0 or x_min >= W:
            continue
        # 1 / depth is flat over the picture: gx x + gy y + g0, from the largest of its triangles
        best, gx, gy, g0 = 0.0, 0.0, 0.0, 0.0
        for k in range(1, n - 1):
            ux, uy, uz = c[k, 0] - c[0, 0], c[k, 1] - c[0, 1], c[k, 2] - c[0, 2]
            vx, vy, vz = c[k + 1, 0] - c[0, 0], c[k + 1, 1] - c[0, 1], c[k + 1, 2] - c[0, 2]
            d = ux * vy - uy * vx
            if abs(d) > abs(best):
                best = d
                gx, gy = (uz * vy - uy * vz) / d, (ux * vz - uz * vx) / d
                g0 = c[0, 2] - gx * c[0, 0] - gy * c[0, 1]
        if abs(best) < 1e-3:
            continue
        for yy in range(int(max(0.0, math.floor(lo))), int(min(H - 1.0, math.ceil(hi))) + 1):
            y, xa, xb = yy + 0.5, 1e30, -1e30
            for k in range(n):
                j = (k + 1) % n
                y0, y1 = c[k, 1], c[j, 1]
                if (y0 <= y) != (y1 <= y):
                    x = c[k, 0] + (c[j, 0] - c[k, 0]) * (y - y0) / (y1 - y0)
                    xa, xb = min(xa, x), max(xb, x)
            if xa > xb:
                continue
            i0, i1 = int(math.ceil(max(0.5, xa + 1e-4) - 0.5)), int(math.floor(min(W - 0.5, xb - 1e-4) - 0.5))
            g = np.float32(g0 + gy * y + gx * 0.5)
            row, sx = near[yy], np.float32(gx)
            for xx in range(i0, i1 + 1):
                row[xx] = max(row[xx], g + sx * np.float32(xx))
    th, tw = (H + TILE - 1) // TILE, (W + TILE - 1) // TILE
    out = np.full((th, tw), np.float32(1e30), np.float32)
    for yy in range(H):
        t, row = out[yy // TILE], near[yy]
        for tx in range(tw):
            m = t[tx]
            for xx in range(tx * TILE, min(W, tx * TILE + TILE)):
                m = min(m, row[xx])
            t[tx] = m
    return out


@njit(cache=True)
def unseen(box, cam, wall, W, H):
    """Whether nothing in a box (lo, hi) can be in the picture: beyond one side of it, or behind the set's walls."""
    tx, ty = W / 2 / cam[12], H / 2 / cam[12]
    left = right = up = down = back = True
    x0 = y0 = z0 = 1e30
    x1 = y1 = -1e30
    for c in range(8):
        dx = box[3 if c & 1 else 0] - cam[0]
        dy = box[4 if c & 2 else 1] - cam[1]
        dz = box[5 if c & 4 else 2] - cam[2]
        x = dx * cam[3] + dy * cam[4] + dz * cam[5]
        y = dx * cam[6] + dy * cam[7] + dz * cam[8]
        z = dx * cam[9] + dy * cam[10] + dz * cam[11]
        back = back and z < NEAR * 0.5
        left, right = left and x < -tx * z - 1e-3, right and x > tx * z + 1e-3
        down, up = down and y < -ty * z - 1e-3, up and y > ty * z + 1e-3
        z0 = min(z0, z)
        if z > NEAR:
            px, py = W / 2 + cam[12] * x / z, H / 2 - cam[12] * y / z
            x0, x1, y0, y1 = min(x0, px), max(x1, px), min(y0, py), max(y1, py)
    if left or right or up or down or back:
        return True
    return z0 > NEAR and behind(x0, y0, x1, y1, z0, wall, W, H)


@njit(cache=True)
def behind(x0, y0, x1, y1, z, wall, W, H):
    """Whether whatever is in this rectangle of the picture, no nearer than z, is behind the set's walls."""
    w = BEHIND / z
    for ty in range(int(max(0.0, y0 - 1)) // TILE, int(min(H - 1.0, y1 + 1)) // TILE + 1):
        for tx in range(int(max(0.0, x0 - 1)) // TILE, int(min(W - 1.0, x1 + 1)) // TILE + 1):
            if wall[ty, tx] < w:
                return False
    return True


@njit(cache=True)
def lights(x, y, z, li, wi, ke, out):
    """Show.light and Show.glow at a place: out[0:3] multiplies its ordinary light, out[3:6] adds. li: the hall, the bar, the stage, its wash (and
    the blackout's own glow); wi: the Wisps' small lamps; ke: the gags' lamps (Show.KEYS)."""
    n = li.shape[0]
    far = z < 566
    for c in range(3):
        out[c], out[3 + c] = 1.0, 0.0
    for i in range(ke.shape[0]):
        d2 = ((x - ke[i, 0]) ** 2 + (y - ke[i, 1]) ** 2 + (z - ke[i, 2]) ** 2) / ke[i, 3] ** 2
        k = min(1.0, max(0.0, 1 - d2)) ** 2
        for c in range(3):
            out[3 + c] += k * ke[i, 4 + c]
    if n == 3:                                # before the show: the moon out of doors (Show.moon), or plain
        for c in range(3):
            out[c] = li[c]
    if far:                                   # outside: only the gags' lamps (the moon on the giants at the window)
        return
    for i in range(wi.shape[0]):
        d2 = ((x - wi[i, 0]) ** 2 + (y - wi[i, 1]) ** 2 * 0.55 + (z - wi[i, 2]) ** 2) / wi[i, 3] ** 2
        k = min(1.0, max(0.0, 1 - d2)) ** 2 * wi[i, 4]
        for c in range(3):
            out[3 + c] += k * wi[i, 5 + c]
    if n == 0 or n == 3:
        return
    stage = z >= 599.6
    wash = min(1.0, max(0.0, (z - 588) / 11)) * 0.35 * li[2]
    near = 1.0 if stage else min(1.0, max(0.0, (z - 580) / 19)) * 0.75 + 0.12
    for c in range(3):
        if stage:
            out[c] = li[2] * li[3 + c]
        elif z < 574.6 and x > 16:
            out[c] = li[1] * (1.0, 0.96, 0.88)[c]
        else:
            out[c] = li[0] + wash * li[3 + c]
        out[3 + c] = li[6 + c] + out[3 + c] if n > 6 else near * 0.24 * li[2] * li[3 + c] + out[3 + c]


@njit(cache=True)
def house(P, UV, tid, rgb, mid, shade, box, li, wi, ke, wall, cam, W, H):
    """What can be seen of the set, for quads (box: runs(P)), each face in the show's light at its middle (mid) when there is any."""
    n, most = 0, 4096
    oP, oUV, oT, oC = np.empty((most, 4, 3)), np.empty((most, 4, 2)), np.empty(most, np.int64), np.empty((most, 4, 3))
    lt, focal = np.empty(6), cam[12]
    for r in range(box.shape[0]):
        if unseen(box[r], cam, wall, W, H):
            continue
        for i in range(r * RUN, min(P.shape[0], (r + 1) * RUN)):
            z0, x0, x1, y0, y1 = 1e30, 1e30, -1e30, 1e30, -1e30
            for k in range(4):
                dx, dy, dz = P[i, k, 0] - cam[0], P[i, k, 1] - cam[1], P[i, k, 2] - cam[2]
                z = dx * cam[9] + dy * cam[10] + dz * cam[11]
                z0 = min(z0, z)
                if z > NEAR:
                    x = W / 2 + focal * (dx * cam[3] + dy * cam[4] + dz * cam[5]) / z
                    y = H / 2 - focal * (dx * cam[6] + dy * cam[7] + dz * cam[8]) / z
                    x0, x1, y0, y1 = min(x0, x), max(x1, x), min(y0, y), max(y1, y)
            if z0 > NEAR and (x1 < -1 or x0 >= W + 1 or y1 < -1 or y0 >= H + 1 or behind(x0, y0, x1, y1, z0, wall, W, H)):
                continue
            if n == most:
                most *= 2
                oP, oUV, oT, oC = np.concatenate((oP, oP)), np.concatenate((oUV, oUV)), np.concatenate((oT, oT)), np.concatenate((oC, oC))
            oP[n], oUV[n], oT[n], oC[n] = P[i], UV[i], tid[i], rgb[i]
            if li.shape[0]:
                lights(mid[i, 0], mid[i, 1], mid[i, 2], li, wi, ke, lt)
                for k in range(4):
                    for c in range(3):
                        oC[n, k, c] = min(1.0, max(0.0, rgb[i, k, c] * lt[c] + lt[3 + c] * shade[i]))
            n += 1
    return oP[:n], oUV[:n], oT[:n], oC[:n]


@njit(cache=True)
def paint(P, base, clip, flat, glow, glow_rgb):
    """The colours of a mesh's faces: base x each one's own shade (flat: as it is; clip: no more than 1), the glowing ones glow_rgb."""
    out = np.empty(P.shape)
    for i in range(P.shape[0]):
        sh = 1.0 if flat else face_shade(P[i])
        for c in range(3):
            v = glow_rgb[c] if glow[i] else base[c] * sh
            if clip and not glow[i]:
                v = min(1.0, max(0.0, v))
            for k in range(4):
                out[i, k, c] = v
    return out


@njit(cache=True)
def paint_mob(P, C, M, lit):
    """A captured mob's colours: its own x the light where it stands x each face's shade; what glows as it is."""
    out = np.empty(P.shape)
    for i in range(P.shape[0]):
        sh = 1.0
        if M[i] != ADD:
            ax, ay, az = P[i, 1, 0] - P[i, 0, 0], P[i, 1, 1] - P[i, 0, 1], P[i, 1, 2] - P[i, 0, 2]
            bx, by, bz = P[i, 2, 0] - P[i, 0, 0], P[i, 2, 1] - P[i, 0, 1], P[i, 2, 2] - P[i, 0, 2]
            nx, ny, nz = ay * bz - az * by, az * bx - ax * bz, ax * by - ay * bx
            m = math.sqrt(nx * nx + ny * ny + nz * nz) + 1e-9
            sh = 0.55 + 0.45 * min(1.0, abs((nx / m * 0.2 + ny / m - nz / m * 0.7) / 1.24))
        for c in range(3):
            s = 1.0 if M[i] == ADD else lit[c] * sh
            for k in range(4):
                out[i, k, c] = C[i, k, c] * s
    return out


@njit(cache=True, fastmath=True)
def glows(at, rad, rgb, alpha, eye, cr, cu, cf, focal, color, depth):
    """Soft round lights facing the camera, additive, tested against depth (client/FinaleFx's radial fans)."""
    H, W = depth.shape
    for i in range(at.shape[0]):
        dx, dy, dz = at[i, 0] - eye[0], at[i, 1] - eye[1], at[i, 2] - eye[2]
        z = dx * cf[0] + dy * cf[1] + dz * cf[2]
        if z <= NEAR:
            continue
        sx = W / 2 + focal * (dx * cr[0] + dy * cr[1] + dz * cr[2]) / z
        sy = H / 2 - focal * (dx * cu[0] + dy * cu[1] + dz * cu[2]) / z
        r = focal * rad[i] / z
        if r < 0.5 or sx + r < 0 or sx - r >= W or sy + r < 0 or sy - r >= H:
            continue
        for yy in range(int(max(0, sy - r)), int(min(H - 1, sy + r)) + 1):
            for xx in range(int(max(0, sx - r)), int(min(W - 1, sx + r)) + 1):
                d = math.sqrt((xx + 0.5 - sx) ** 2 + (yy + 0.5 - sy) ** 2) / r
                if d >= 1 or z >= depth[yy, xx]:
                    continue
                k = (1 - d) * alpha[i]
                for c in range(3):
                    color[yy, xx, c] = min(1.0, color[yy, xx, c] + rgb[i, c] * k)


@njit(cache=True, fastmath=True)
def curve(level):
    f = min(15.0, max(0.0, level)) / 15
    b = f / (4 - 3 * f)
    return 0.5 * b + 0.5 * (1 - (1 - b) ** 4)


@njit(cache=True, fastmath=True)
def ground(cam, depth):
    """How far the ground is, before anything stands on it (backdrop colours it, where it is still to be seen)."""
    H, W = depth.shape
    focal = cam[12]
    for yy in range(H):
        cy = -(yy + 0.5 - H / 2) / focal
        for xx in range(W):
            cx = (xx + 0.5 - W / 2) / focal
            dy = cam[10] + cx * cam[4] + cy * cam[7]
            t = (64.0 - cam[1]) / dy if dy < -1e-4 else -1.0
            if t > 0:
                x, z = cam[0] + (cam[9] + cx * cam[3] + cy * cam[6]) * t, cam[2] + (cam[11] + cx * cam[5] + cy * cam[8]) * t
                bx, bz = int(math.floor(x)), int(math.floor(z))
                if (-48 <= bx <= 64 and -44 <= bz <= 88) or (abs(bx + 0.5 - 13.5) < 6 and bz <= 260 and bz >= -44):
                    depth[yy, xx] = t


@njit(cache=True, fastmath=True)
def backdrop(eye, cr, cu, cf, focal, color, depth, bare, data, grass, path, dirt, tint, night, warm, candles, level, shadows):
    """The sky (with the moon) and the ground: lot, worn earth, road, lit by the candles, each actor's blob shadow on it.
    Only where the depth is still the ground's own (bare)."""
    H, W = depth.shape
    md1, md2 = 1 / math.sqrt(1 + 0.087 ** 2), 0.087 / math.sqrt(1 + 0.087 ** 2)
    c_moon, c_halo = math.cos(math.radians(3.2)), math.cos(math.radians(12))
    for yy in range(H):
        cy = -(yy + 0.5 - H / 2) / focal
        for xx in range(W):
            if depth[yy, xx] != bare[yy, xx]:
                continue
            cx = (xx + 0.5 - W / 2) / focal
            dx, dy, dz = cf[0] + cx * cr[0] + cy * cu[0], cf[1] + cx * cr[1] + cy * cu[1], cf[2] + cx * cr[2] + cy * cu[2]
            t = (64.0 - eye[1]) / dy if dy < -1e-4 else -1.0
            if t > 0:
                x, z = eye[0] + dx * t, eye[2] + dz * t
                bx, bz = int(math.floor(x)), int(math.floor(z))
                dr = abs(bx + 0.5 - 13.5)
                if (-48 <= bx <= 64 and -44 <= bz <= 88) or (dr < 6 and bz <= 260 and bz >= -44):
                    onp = dr < 2.2 and bz > 1
                    h = ((bx * 73856093) ^ (bz * 19349663)) & 0xffff
                    worn = -3 <= bx <= 18 and -4 <= bz <= 13
                    o = int((z - bz) * 16) * 16 + int((x - bx) * 16)
                    if (worn and h % 3 == 0 and not onp) or (onp and h % 7 == 0):
                        o += dirt
                    elif onp:
                        o += path
                    else:
                        o += grass
                    dmin = 99.0
                    for k in range(candles.shape[0]):
                        # the light flood from block centre to block centre, blended across blocks (smooth lighting)
                        dmin = min(dmin, abs(x - candles[k, 0]) + abs(64.5 - candles[k, 1]) + abs(z - candles[k, 2]))
                    lv = curve(level - dmin)
                    sh = 1.0
                    for k in range(shadows.shape[0]):
                        e = math.sqrt((x - shadows[k, 0]) ** 2 + (z - shadows[k, 1]) ** 2) / shadows[k, 2]
                        if e < 1:
                            sh = min(sh, 1 - shadows[k, 3] * (1 - e * e))
                    for c in range(3):
                        g = data[o, c] * (tint[c] if not onp and o >= grass and o < grass + 256 else 1.0)
                        g = g * min(1.0, night[c] + warm[c] * lv) * sh
                        color[yy, xx, c] = g
                    continue
            inv = 1 / math.sqrt(dx * dx + dy * dy + dz * dz)
            up = dy * inv
            k = math.sqrt(max(0.0, min(1.0, up)))
            cos = (dy * md1 + dz * md2) * inv
            halo = max(0.0, (cos - c_halo) / (1 - c_halo)) ** 3 * 0.25
            for c in range(3):
                s = (0.05, 0.065, 0.11)[c] * (1 - k) + (0.012, 0.016, 0.04)[c] * k + halo * (0.7, 0.75, 0.9)[c]
                color[yy, xx, c] = (0.93, 0.94, 0.86)[c] if cos > c_moon else s


@njit(cache=True)
def stars(px, py, b, size, color, depth, bare):
    H, W = depth.shape
    for i in range(px.shape[0]):
        x, y = px[i], py[i]
        if 0 <= x < W - 1 and 0 <= y < H - 1 and bare[y, x] > 1e8:
            for yy in range(y, y + size):
                for xx in range(x, x + size):
                    if depth[yy, xx] == bare[yy, xx]:
                        for c in range(3):
                            color[yy, xx, c] = max(color[yy, xx, c], np.float32(b[i]))


@njit(cache=True, fastmath=True)
def finish(color, depth, flash, flash_rgb):
    """The night's fog by depth, then a flash over everything."""
    for y in range(depth.shape[0]):
        for x in range(depth.shape[1]):
            if flash == 0 and (depth[y, x] <= 48 or depth[y, x] > 1e8):
                continue
            k = (depth[y, x] - 48) / 62
            k = 0.0 if k <= 0 or depth[y, x] > 1e8 else min(1.0, k)
            for c in range(3):
                v = color[y, x, c] * (1 - k) + (0.05, 0.065, 0.11)[c] * k
                color[y, x, c] = v * (1 - flash) + flash_rgb[c] * flash


@njit(cache=True)
def block_level(p, at, level):
    """The most any light block gives each place (Manhattan fall-off, as the game's)."""
    out = np.zeros(p.shape[0])
    for i in range(p.shape[0]):
        m = -1e30
        for k in range(at.shape[0]):
            m = max(m, level[k] - (abs(p[i, 0] - at[k, 0]) + abs(p[i, 1] - at[k, 1]) + abs(p[i, 2] - at[k, 2])))
        out[i] = min(15.0, max(0.0, m))
    return out


@njit(cache=True)
def box_of(P):
    """(lo, hi) of n x 4 x 3 corners."""
    out = np.array([1e30, 1e30, 1e30, -1e30, -1e30, -1e30])
    for i in range(P.shape[0]):
        for k in range(4):
            for r in range(3):
                out[r], out[3 + r] = min(out[r], P[i, k, r]), max(out[3 + r], P[i, k, r])
    return out


@njit(cache=True)
def placed_box(box, A):
    """The box round a box placed by A."""
    out = np.empty(6)
    for r in range(3):
        lo = hi = A[r, 3]
        for k in range(3):
            a, b = A[r, k] * box[k], A[r, k] * box[3 + k]
            lo, hi = lo + min(a, b), hi + max(a, b)
        out[r], out[3 + r] = lo, hi
    return out


@njit(cache=True, fastmath=True)
def bytes_of(a, size):
    """The picture in bytes, 0 to 255; at size 2 brought down from twice the size by a 2 x 2 box (anti-aliasing for the final render)."""
    H, W = a.shape[0] // size, a.shape[1] // size
    out = np.empty((H, W, 3), np.uint8)
    for y in range(H):
        for x in range(W):
            for c in range(3):
                v = a[y, x, c] if size == 1 else np.float32(0.25 * (a[2 * y, 2 * x, c] + a[2 * y + 1, 2 * x, c] + a[2 * y, 2 * x + 1, c] + a[2 * y + 1, 2 * x + 1, c]))
                out[y, x, c] = np.uint8(min(np.float32(1), max(np.float32(0), v)) * np.float32(255))
    return out


@njit(cache=True)
def hierarchy(parent, pivot, R, P, S, hidden):
    """Bone matrices (geo px) from each bone's rotation (rest + keyed, degrees), offset and scale; and whether it is drawn."""
    n = parent.shape[0]
    M, vis = np.zeros((n, 4, 4)), np.ones(n, np.bool_)
    for i in range(n):
        a, b, c = math.radians(-R[i, 0]), math.radians(R[i, 1]), math.radians(-R[i, 2])
        ca, sa, cb, sb, cc, sc = math.cos(a), math.sin(a), math.cos(b), math.sin(b), math.cos(c), math.sin(c)
        L = np.zeros((4, 4))
        L[0, 0], L[0, 1], L[0, 2] = cc * cb, cc * sb * sa - sc * ca, cc * sb * ca + sc * sa
        L[1, 0], L[1, 1], L[1, 2] = sc * cb, sc * sb * sa + cc * ca, sc * sb * ca - cc * sa
        L[2, 0], L[2, 1], L[2, 2] = -sb, cb * sa, cb * ca
        for r in range(3):
            t = pivot[i, r] + (-P[i, r] if r == 0 else P[i, r])
            for k in range(3):
                L[r, k] *= S[i, k]
                t -= L[r, k] * pivot[i, k]
            L[r, 3] = t
        L[3, 3] = 1
        vis[i] = (not hidden[i]) and min(abs(S[i, 0]), abs(S[i, 1]), abs(S[i, 2])) > 1e-3
        if parent[i] >= 0:
            vis[i] = vis[i] and vis[parent[i]]
            A = M[parent[i]]
            for r in range(4):
                for k in range(4):
                    M[i, r, k] = A[r, 0] * L[0, k] + A[r, 1] * L[1, k] + A[r, 2] * L[2, k] + A[r, 3] * L[3, k]
        else:
            M[i] = L
    return M, vis


@njit(cache=True)
def skin(E, M, vis, P0, bone, mirror):
    """The rig's faces in the world (E: entity matrix at block scale / 16) with each face's light shade; hidden bones left out."""
    keep = 0
    for f in range(bone.shape[0]):
        keep += vis[bone[f]]
    out, idx, shade = np.empty((keep, 4, 3)), np.empty(keep, np.int64), np.empty(keep)
    j = 0
    for f in range(bone.shape[0]):
        b = bone[f]
        if not vis[b]:
            continue
        for k in range(4):
            p = P0[f, k]
            x = M[b, 0, 0] * p[0] + M[b, 0, 1] * p[1] + M[b, 0, 2] * p[2] + M[b, 0, 3]
            y = M[b, 1, 0] * p[0] + M[b, 1, 1] * p[1] + M[b, 1, 2] * p[2] + M[b, 1, 3]
            z = M[b, 2, 0] * p[0] + M[b, 2, 1] * p[1] + M[b, 2, 2] * p[2] + M[b, 2, 3]
            x = x * mirror
            for r in range(3):
                out[j, k, r] = E[r, 0] * x + E[r, 1] * y + E[r, 2] * z + E[r, 3]
        shade[j] = face_shade(out[j])
        idx[j] = f
        j += 1
    return out, idx, shade


@njit(cache=True)
def face_shade(q):
    ax, ay, az = q[1, 0] - q[0, 0], q[1, 1] - q[0, 1], q[1, 2] - q[0, 2]
    bx, by, bz = q[3, 0] - q[0, 0], q[3, 1] - q[0, 1], q[3, 2] - q[0, 2]
    nx, ny, nz = ay * bz - az * by, az * bx - ax * bz, ax * by - ay * bx
    m = math.sqrt(nx * nx + ny * ny + nz * nz) + 1e-12
    nx, ny, nz = nx / m, ny / m, nz / m
    return 0.6 * nx * nx + 0.8 * nz * nz + (1.0 if ny > 0 else 0.5) * ny * ny


@njit(cache=True)
def shades(P):
    out = np.empty(P.shape[0])
    for i in range(P.shape[0]):
        out[i] = face_shade(P[i])
    return out
