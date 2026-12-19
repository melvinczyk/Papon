"""Act II's other actors for the animatic (tools/finale_animatic.py), drawn the way the game draws them:
  - the pig, its ghost, the chicken jockey: Minecraft's own models (ModelPart boxes, their texOffs, pivots and rotations as in
    PigModel / ChickenModel / ZombieModel 1.20.1) on the textures out of the game jar;
  - La Mano, El Gigante's hand: palm, knuckles, three bones a finger, the thumb, its forearm's two bones up out of the ground and
    the Catrin's cuff (black sleeve, white shirt cuff, gold link), sized to the van it lifts.
Every model comes out as (P n,4,3 world, UV n,4,2 texels); the caller draws it on its texture.
"""
import math

import numpy as np

PX = 1 / 16


def _rot(x=0.0, y=0.0, z=0.0):
    """ModelPart's rotation (zRot, yRot, xRot applied in that order: Rz Ry Rx), radians, in model space."""
    cx, sx, cy, sy, cz, sz = math.cos(x), math.sin(x), math.cos(y), math.sin(y), math.cos(z), math.sin(z)
    rx = np.array([[1, 0, 0], [0, cx, -sx], [0, sx, cx]])
    ry = np.array([[cy, 0, sy], [0, 1, 0], [-sy, 0, cy]])
    rz = np.array([[cz, -sz, 0], [sz, cz, 0], [0, 0, 1]])
    return rz @ ry @ rx


def box(u, v, x0, y0, z0, w, h, d, mirror=False):
    """A ModelPart cube (model px, y down, its front at -z): 6 faces (4 corners each) and their texels, as CubeListBuilder lays
    them out from texOffs (u, v)."""
    x1, y1, z1 = x0 + w, y0 + h, z0 + d
    faces = [
        # front (-z): its left on the model's -x
        ([(x0, y0, z0), (x1, y0, z0), (x1, y1, z0), (x0, y1, z0)], (u + d, v + d, u + d + w, v + d + h)),
        # back (+z)
        ([(x1, y0, z1), (x0, y0, z1), (x0, y1, z1), (x1, y1, z1)], (u + 2 * d + w, v + d, u + 2 * d + 2 * w, v + d + h)),
        # its sides
        ([(x1, y0, z0), (x1, y0, z1), (x1, y1, z1), (x1, y1, z0)], (u, v + d, u + d, v + d + h)),
        ([(x0, y0, z1), (x0, y0, z0), (x0, y1, z0), (x0, y1, z1)], (u + d + w, v + d, u + 2 * d + w, v + d + h)),
        # top, bottom
        ([(x0, y0, z1), (x1, y0, z1), (x1, y0, z0), (x0, y0, z0)], (u + d, v, u + d + w, v + d)),
        ([(x0, y1, z0), (x1, y1, z0), (x1, y1, z1), (x0, y1, z1)], (u + d + w, v, u + d + 2 * w, v + d)),
    ]
    out = []
    for c, (a, b, e, f) in faces:
        uv = [(a, b), (e, b), (e, f), (a, f)]
        if mirror:
            uv = [(e, b), (a, b), (a, f), (e, f)]
        out.append((np.array(c, float), np.array(uv, float)))
    return out


def part(pivot, rot, boxes, scale=1.0, shift=(0, 0, 0)):
    """A part's boxes in model space: rotated about its pivot, then (a baby's parts) scaled about the model's origin and shifted."""
    R = _rot(*rot)
    out = []
    for c, uv in boxes:
        p = c @ R.T + pivot
        out.append((p * scale + shift, uv))
    return out


def pig(swing=0.0, head_pitch=0.0, head_yaw=0.0):
    """PigModel (QuadrupedModel, leg height 6): head + snout, body turned flat, four legs (swinging as QuadrupedModel's do, the
    diagonal pairs together, by {@code swing} radians). pig.png 64x32."""
    q = part((0, 12, -6), (math.radians(head_pitch), math.radians(head_yaw), 0), box(0, 0, -4, -4, -8, 8, 8, 8) + box(16, 16, -2, 0, -9, 4, 3, 1))
    q += part((0, 11, 2), (math.pi / 2, 0, 0), box(28, 8, -5, -10, -7, 10, 16, 8))
    for (x, z), s in zip(((-3, 7), (3, 7), (-3, -5), (3, -5)), (1, -1, -1, 1)):
        q += part((x, 18, z), (s * swing, 0, 0), box(0, 16, -2, 0, -2, 4, 6, 4))
    return q


def chicken(flap=0.0):
    """ChickenModel: head, beak, wattle, body turned flat, legs, wings (flapping as it runs). chicken.png 64x32."""
    q = part((0, 15, -4), (0, 0, 0), box(0, 0, -2, -6, -2, 4, 6, 3) + box(14, 0, -2, -4, -4, 4, 2, 2) + box(14, 4, -1, -2, -3, 2, 2, 2))
    q += part((0, 16, 0), (math.pi / 2, 0, 0), box(0, 9, -3, -4, -3, 6, 8, 6))
    q += part((-2, 19, 1), (0.6 * math.sin(flap), 0, 0), box(26, 0, -1, 0, -3, 3, 5, 3))
    q += part((1, 19, 1), (-0.6 * math.sin(flap), 0, 0), box(26, 0, -1, 0, -3, 3, 5, 3))
    q += part((-4, 13, 0), (0, 0, 0.9 + 0.5 * math.sin(flap * 2)), box(24, 13, 0, 0, -3, 1, 4, 6))
    q += part((4, 13, 0), (0, 0, -0.9 - 0.5 * math.sin(flap * 2)), box(24, 13, -1, 0, -3, 1, 4, 6))
    return q


def baby_zombie_riding(shake=0.0):
    """ZombieModel as a baby riding (HumanoidModel: riding legs, the zombie's arms out in front, head 0.75, body 0.5).
    zombie.png 64x64. Its feet origin at model (0, 24, 0) as usual; seated, its hips sit 6 px over that."""
    s, lift = 0.5, (0, 12, 0)
    q = part((0, 0, 0), (shake * 0.3, 0.25 * shake, 0), box(0, 0, -4, -8, -4, 8, 8, 8), scale=0.75, shift=lift)
    q += part((0, 0, 0), (0, 0, 0), box(16, 16, -4, 0, -2, 8, 12, 4), scale=s, shift=lift)
    q += part((-5, 2, 0), (-math.pi / 2 - 0.4 * shake, 0, 0), box(40, 16, -3, -2, -2, 4, 12, 4), scale=s, shift=lift)
    q += part((5, 2, 0), (-math.pi / 2 + 0.4 * shake, 0, 0), box(40, 16, -1, -2, -2, 4, 12, 4, mirror=True), scale=s, shift=lift)
    q += part((-1.9, 12, 0), (-1.4137, math.pi / 10, 0), box(0, 16, -2, 0, -2, 4, 12, 4), scale=s, shift=lift)
    q += part((1.9, 12, 0), (-1.4137, -math.pi / 10, 0), box(0, 16, -2, 0, -2, 4, 12, 4, mirror=True), scale=s, shift=lift)
    return q


def to_world(q, M):
    """Model px (y down, front -z) to the world the way LivingEntityRenderer does (scale -1 -1 1, 1.501 up), then M (4x4: the
    entity's place, Ry(180 - yaw), any tilt)."""
    P = np.array([c for c, _ in q], float)
    UV = np.array([uv for _, uv in q], float)
    loc = np.stack([-P[..., 0] * PX, 1.501 - P[..., 1] * PX, P[..., 2] * PX], -1)
    W = loc @ M[:3, :3].T + M[:3, 3]
    return W, UV


# ---------------------------------------------------------------- Act III's line (finale/Rope): the stand-ins the game draws when a
# mob's mod is missing, and the vanilla mobs in it (models as in 1.20.1's CreeperModel, EndermanModel, HumanoidModel, SlimeModel,
# SpiderModel)


def _head(head):
    pitch, yaw = head
    return (math.radians(pitch), math.radians(-yaw), 0)


def humanoid(head=(0, 0), walk=0.0, arms=0.0, tex64=True):
    """HumanoidModel (zombie.png 64x64): {@code arms} radians forward (a zombie's pi/2), {@code walk} the legs' swing."""
    q = part((0, 0, 0), _head(head), box(0, 0, -4, -8, -4, 8, 8, 8))
    q += part((0, 0, 0), (0, 0, 0), box(16, 16, -4, 0, -2, 8, 12, 4))
    q += part((-5, 2, 0), (-arms + walk, 0, 0), box(40, 16, -3, -2, -2, 4, 12, 4))
    q += part((5, 2, 0), (-arms - walk, 0, 0), box(32, 48, -1, -2, -2, 4, 12, 4) if tex64 else box(40, 16, -1, -2, -2, 4, 12, 4, mirror=True))
    q += part((-1.9, 12, 0), (-walk, 0, 0), box(0, 16, -2, 0, -2, 4, 12, 4))
    q += part((1.9, 12, 0), (walk, 0, 0), box(16, 48, -2, 0, -2, 4, 12, 4) if tex64 else box(0, 16, -2, 0, -2, 4, 12, 4, mirror=True))
    return q


def creeper(head=(0, 0), walk=0.0):
    """CreeperModel (creeper.png 64x32)."""
    q = part((0, 6, 0), _head(head), box(0, 0, -4, -8, -4, 8, 8, 8))
    q += part((0, 6, 0), (0, 0, 0), box(16, 16, -4, 0, -2, 8, 12, 4))
    for (x, z), s in zip(((-2, 4), (2, 4), (-2, -4), (2, -4)), (1, -1, -1, 1)):
        q += part((x, 18, z), (s * walk, 0, 0), box(0, 16, -2, 0, -2, 4, 6, 4))
    return q


def enderman(head=(0, 0), walk=0.0):
    """EndermanModel (enderman.png 64x32): long arms and legs, the body up high."""
    q = part((0, -13, 0), _head(head), box(0, 0, -4, -8, -4, 8, 8, 8))
    q += part((0, -14, 0), (0, 0, 0), box(32, 16, -4, 0, -2, 8, 12, 4))
    q += part((-5, -12, 0), (walk * 0.5, 0, 0), box(56, 0, -1, -2, -1, 2, 30, 2))
    q += part((5, -12, 0), (-walk * 0.5, 0, 0), box(56, 0, -1, -2, -1, 2, 30, 2, mirror=True))
    q += part((-2, -5, 0), (-walk * 0.5, 0, 0), box(56, 0, -1, 0, -1, 2, 30, 2))
    q += part((2, -5, 0), (walk * 0.5, 0, 0), box(56, 0, -1, 0, -1, 2, 30, 2, mirror=True))
    return q


def slime():
    """SlimeModel's outer cube (slime.png 64x32), size 1: the renderer scales it by the slime's size."""
    return part((0, 0, 0), (0, 0, 0), box(0, 0, -4, 16, -4, 8, 8, 8))


def spider(head=(0, 0), walk=0.0):
    """SpiderModel (cave_spider.png 64x32; a cave spider is drawn at 0.7)."""
    q = part((0, 15, -3), _head(head), box(32, 4, -4, -4, -8, 8, 8, 8))
    q += part((0, 15, 0), (0, 0, 0), box(0, 0, -3, -3, -3, 6, 6, 6))
    q += part((0, 15, 9), (0, 0, 0), box(0, 12, -5, -4, -6, 10, 8, 12))
    q8 = math.pi / 8
    for z, yr, zr in ((2, 2 * q8, 2 * q8), (1, q8, 0.58), (0, -q8, 0.58), (-1, -2 * q8, 2 * q8)):
        sw = walk * (1 if z % 2 else -1)
        q += part((-4, 15, z), (0, yr + sw, -zr), box(18, 0, -15, -1, -1, 16, 2, 2))
        q += part((4, 15, z), (0, -yr - sw, zr), box(18, 0, -1, -1, -1, 16, 2, 2))
    return q


STANDIN = {'kobold': (0.55, 0.42, 0.30), 'swarm_spider': (0.20, 0.18, 0.18), 'froglin': (0.45, 0.62, 0.30), 'frowzy': (0.50, 0.55, 0.42),
           'nehemoth': (0.30, 0.24, 0.30), 'spider_pig': (0.85, 0.55, 0.55), 'volt': (0.95, 0.85, 0.30), 'raccoon': (0.50, 0.48, 0.45),
           'witch': (0.35, 0.25, 0.45), 'emu': (0.40, 0.35, 0.30), 'seagull': (0.92, 0.92, 0.90), 'skyvern': (0.55, 0.70, 0.75),
           'skyvern_segment': (0.50, 0.65, 0.70), 'mutant_zombie': (0.30, 0.45, 0.35), 'mariachi': (0.15, 0.12, 0.14)}


def standin(kind, hx, hz, h, head=(0, 0)):
    """A modded mob as coloured boxes the simulator's size: a body and a head (turned with its own head), world units about its
    feet, front -z (as the vanilla models are, before Ry(180 - yaw))."""
    col = np.array(STANDIN.get(kind, (0.6, 0.6, 0.6)))
    long = hz > hx * 1.4
    bh = h * (0.55 if long else 0.7)
    body = _cuboid((-hx, 0, -hz), (hx, bh, hz))
    hs = min(hx, hz, h * 0.3) * (1.1 if long else 1.0)
    pivot = np.array([0, bh, -hz * 0.85 if long else 0])
    R = _rot(*_head(head))
    head_box = [f @ R.T + pivot for f in _cuboid((-hs, 0, -hs * (1.4 if long else 1)), (hs, hs * 2, hs * (0.6 if long else 1)))]
    return [(body, col), (head_box, col * 1.12)]


def _cuboid(lo, hi):
    (x0, y0, z0), (x1, y1, z1) = lo, hi
    c = np.array([[x0, y0, z0], [x1, y0, z0], [x1, y1, z0], [x0, y1, z0], [x0, y0, z1], [x1, y0, z1], [x1, y1, z1], [x0, y1, z1]], float)
    return [c[[0, 1, 2, 3]], c[[5, 4, 7, 6]], c[[4, 0, 3, 7]], c[[1, 5, 6, 2]], c[[3, 2, 6, 7]], c[[4, 5, 1, 0]]]


# ---------------------------------------------------------------- La Mano

BONE = np.array([0.93, 0.90, 0.80])
SLEEVE, SHIRT, GOLD = np.array([0.08, 0.07, 0.09]), np.array([0.95, 0.95, 0.93]), np.array([0.95, 0.75, 0.25])


def prism(a, b, w, h, up=(0, 1, 0)):
    """A box from a to b, w across and h up (its up as near `up` as it can be): 6 faces."""
    a, b = np.asarray(a, float), np.asarray(b, float)
    f = b - a
    n = np.linalg.norm(f)
    f = f / n if n > 1e-6 else np.array([0, 0, 1.0])
    r = np.cross(f, up)
    if np.linalg.norm(r) < 1e-4:
        r = np.cross(f, (1, 0, 0))
    r /= np.linalg.norm(r)
    u = np.cross(r, f)
    c = [a + sr * r * w / 2 + su * u * h / 2 for sr, su in ((-1, -1), (1, -1), (1, 1), (-1, 1))]
    c2 = [p + (b - a) for p in c]
    return [np.array(x) for x in ([c[0], c[1], c[2], c[3]], [c2[3], c2[2], c2[1], c2[0]], [c[0], c[3], c2[3], c2[0]],
                                  [c[1], c2[1], c2[2], c[2]], [c[3], c[2], c2[2], c2[3]], [c[0], c2[0], c2[1], c[1]])]


def hand(h):
    """La Mano from the timeline's hand (wrist, root, yaw, grip, flick, thumb): [(faces, colour)]. Hand space: z along its
    fingers (yaw), y up (palm down), x across."""
    yaw = math.radians(h['yaw'])
    F = np.array([-math.sin(yaw), 0, math.cos(yaw)])
    U = np.array([0, 1.0, 0])
    X = np.cross(U, F)
    wrist = np.array(h['wrist'], float)
    root = np.array(h['root'], float)
    flicking = h['yaw'] < 45                           # behind the van for the flick (yaw 0); else the grip (yaw 90)
    g, fl, th = h['grip'], h['flick'], h['thumb']

    def W(x, y, z):
        return wrist + X * x + U * y + F * z

    out = []

    def bone(a, b, w, col=BONE, hgt=None):
        out.append((prism(a, b, w, hgt or w * 0.85), col))

    # the forearm: two bones up out of the ground to the wrist, the sleeve and the shirt cuff over their top
    arm = wrist - root
    side = np.cross(arm / np.linalg.norm(arm), U)
    side = side / (np.linalg.norm(side) + 1e-9)
    for s in (-0.5, 0.5):
        bone(root + side * s * 1.1, wrist + side * s * 0.8 - arm / np.linalg.norm(arm) * 0.6, 0.75)
    d = arm / np.linalg.norm(arm)
    out.append((prism(wrist - d * 3.4, wrist - d * 1.0, 2.5, 2.5), SLEEVE))
    out.append((prism(wrist - d * 1.25, wrist - d * 0.55, 2.8, 2.8), SHIRT))
    out.append((prism(wrist - d * 0.95 + U * 1.4, wrist - d * 0.75 + U * 1.4, 0.35, 0.3), GOLD))
    # the wrist's bones and the palm's: four long bones fanning out to the knuckles
    bone(W(0, 0, -0.2), W(0, 0, 1.3), 2.4, hgt=0.9)
    curls = []
    for i, x in enumerate((-1.65, -0.55, 0.55, 1.65)):
        base, knuckle = W(x * 0.55, 0, 1.1), W(x, -0.05, 4.1)
        bone(base, knuckle, 0.6)
        out.append((prism(knuckle - F * 0.35, knuckle + F * 0.35, 0.8, 0.7), BONE))
        # how far each finger curls: round the van in the grip; for the flick all but the middle in a fist, the middle cocked
        # behind the thumb until it goes (fl 1); a thumbs up: all in a fist
        if flicking:
            c = 1.0 if i != 1 else 1.15 * (1 - fl)
            c = max(c, th * 1.2)
        else:
            c = 0.15 + 0.95 * g
        curls.append(c)
        p, ang = knuckle, 0.0
        for k, length in enumerate((1.7, 1.25, 0.95)):
            ang += c * math.radians(62)
            dirv = F * math.cos(ang) - U * math.sin(ang)
            q = p + dirv * length
            bone(p, q, 0.52 - 0.06 * k)
            p = q
    # the thumb: off the wrist's outer side, in along the palm, or up for the thumbs up
    t0 = W(2.2, -0.1, 0.6)
    up = th
    tdir = (F * 0.75 + X * 0.55) * (1 - up) + U * up
    tdir = tdir / np.linalg.norm(tdir)
    if not flicking:
        tdir = (tdir * (1 - g) + (F * 0.4 - U * 0.9) * g)
        tdir /= np.linalg.norm(tdir)
    p = t0
    for length in (1.4, 1.1, 0.85):
        q = p + tdir * length
        bone(p, q, 0.58)
        p = q
    return out


def faces(parts):
    """[(faces, colour)] to (P n,4,3, colour n,3)."""
    P, C = [], []
    for fs, col in parts:
        for f in fs:
            P.append(f)
            C.append(col)
    return np.array(P, float), np.array(C, float)
