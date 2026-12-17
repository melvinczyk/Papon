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
def quads(P, UV, tid, rgb, mode, alpha, data, table, eye, cr, cu, cf, focal, color, depth):
    """P n,4,3 world; UV n,4,2 texels; tid n; rgb n,4,3 (per corner); alpha n,4."""
    H, W = depth.shape
    pc = np.empty((8, 8), np.float64)         # x y z u v r g b  (+ alpha below)
    pa = np.empty(8, np.float64)
    q = np.empty((4, 8), np.float64)
    qa = np.empty(4, np.float64)
    for i in range(P.shape[0]):
        n_in = 0
        for k in range(4):
            dx, dy, dz = P[i, k, 0] - eye[0], P[i, k, 1] - eye[1], P[i, k, 2] - eye[2]
            q[k, 0] = dx * cr[0] + dy * cr[1] + dz * cr[2]
            q[k, 1] = dx * cu[0] + dy * cu[1] + dz * cu[2]
            q[k, 2] = dx * cf[0] + dy * cf[1] + dz * cf[2]
            q[k, 3], q[k, 4] = UV[i, k, 0], UV[i, k, 1]
            q[k, 5], q[k, 6], q[k, 7] = rgb[i, k, 0], rgb[i, k, 1], rgb[i, k, 2]
            qa[k] = alpha[i, k]
            if q[k, 2] > NEAR:
                n_in += 1
        if n_in == 0:
            continue
        n = 0
        if n_in == 4:
            for k in range(4):
                pc[k] = q[k]
                pa[k] = qa[k]
            n = 4
        else:
            for k in range(4):
                j = (k + 1) % 4
                a_in, b_in = q[k, 2] > NEAR, q[j, 2] > NEAR
                if a_in:
                    pc[n] = q[k]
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
            continue
        off, tw, th = table[tid[i], 0], table[tid[i], 1], table[tid[i], 2]
        md = mode[i]
        for k in range(1, n - 1):
            x0, y0, w0 = pc[0, 0], pc[0, 1], pc[0, 2]
            x1, y1, w1 = pc[k, 0], pc[k, 1], pc[k, 2]
            x2, y2, w2 = pc[k + 1, 0], pc[k + 1, 1], pc[k + 1, 2]
            d = (y1 - y2) * (x0 - x2) + (x2 - x1) * (y0 - y2)
            if abs(d) < 1e-9:
                continue
            ax, bx = int(max(0, math.floor(min(x0, x1, x2)))), int(min(W - 1, math.ceil(max(x0, x1, x2))))
            ay, by = int(max(0, math.floor(min(y0, y1, y2)))), int(min(H - 1, math.ceil(max(y0, y1, y2))))
            for yy in range(ay, by + 1):
                gy = yy + 0.5 - y2
                for xx in range(ax, bx + 1):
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
                    z = 1 / (a0 + a1 + a2)
                    if z >= depth[yy, xx] * 0.99999:       # the far side of a flat plane never fights its near side
                        continue
                    a0, a1, a2 = a0 * z, a1 * z, a2 * z
                    u = int(math.floor(a0 * pc[0, 3] + a1 * pc[k, 3] + a2 * pc[k + 1, 3])) % tw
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
def backdrop(eye, cr, cu, cf, focal, color, depth, data, grass, path, dirt, tint, night, warm, candles, level, shadows):
    """The sky (with the moon) and the ground: lot, worn earth, road, lit by the candles, each actor's blob shadow on it."""
    H, W = depth.shape
    md1, md2 = 1 / math.sqrt(1 + 0.087 ** 2), 0.087 / math.sqrt(1 + 0.087 ** 2)
    c_moon, c_halo = math.cos(math.radians(3.2)), math.cos(math.radians(12))
    for yy in range(H):
        cy = -(yy + 0.5 - H / 2) / focal
        for xx in range(W):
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
                    depth[yy, xx] = t
                    continue
            inv = 1 / math.sqrt(dx * dx + dy * dy + dz * dz)
            up = dy * inv
            k = math.sqrt(max(0.0, min(1.0, up)))
            cos = (dy * md1 + dz * md2) * inv
            halo = max(0.0, (cos - c_halo) / (1 - c_halo)) ** 3 * 0.25
            for c in range(3):
                s = (0.05, 0.065, 0.11)[c] * (1 - k) + (0.012, 0.016, 0.04)[c] * k + halo * (0.7, 0.75, 0.9)[c]
                color[yy, xx, c] = (0.93, 0.94, 0.86)[c] if cos > c_moon else s


@njit(cache=True, fastmath=True)
def finish(color, depth, flash, flash_rgb):
    """The night's fog by depth, then a flash over everything."""
    for y in range(depth.shape[0]):
        for x in range(depth.shape[1]):
            k = (depth[y, x] - 48) / 62
            k = 0.0 if k <= 0 or depth[y, x] > 1e8 else min(1.0, k)
            for c in range(3):
                v = color[y, x, c] * (1 - k) + (0.05, 0.065, 0.11)[c] * k
                color[y, x, c] = v * (1 - flash) + flash_rgb[c] * flash


@njit(cache=True, fastmath=True)
def halve(a):
    """Twice the size down to one: a 2x2 box (anti-aliasing for the final render)."""
    H, W = a.shape[0] // 2, a.shape[1] // 2
    out = np.empty((H, W, 3), np.float32)
    for y in range(H):
        for x in range(W):
            for c in range(3):
                out[y, x, c] = 0.25 * (a[2 * y, 2 * x, c] + a[2 * y + 1, 2 * x, c] + a[2 * y, 2 * x + 1, c] + a[2 * y + 1, 2 * x + 1, c])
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
