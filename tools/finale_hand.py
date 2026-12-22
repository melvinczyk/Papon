"""Where his hands are in the clips he holds something in (Act IV) -> finale/HeldAt.java, generated: his glass in the left fist (a prop of its own: it
slides along the bar before and after; a point guessed in front of him put it on his nose, 2026-12-21) and the announcement in the right (2026-12-22,
the user: "hes not reading it from his hand its just clipping into hisbody"), which turns with the hand too.

    python3.11 tools/finale_hand.py          after gen_finale_anims.py changes any of CLIPS or CARD
    python3.11 tools/finale_hand.py --look g_card,g_card_over [out.png]     those clips drawn with the card in his hand: front, side, from his right front
"""
import os
import sys

import numpy as np

import finale_animatic as A
import finale_raster as R

CLIPS = ('g_amazed', 'g_grin', 'g_notable', 'g_clink')
SCALE = 1.3                      # OfrendaBlocking.GHOST_SCALE
END = (10.5, 1.0, 0.0)           # the end of the left fist (geo px, arm hanging)
GRIP = 0.12                      # the glass stands this far under it (its middle in the fist)
STEP = 2                         # ticks
# the card's clips: how its face is turned in his fingers over each (seconds, degrees round its own upright), how much his wrist turns it to his eyes
# (seconds, 0 stiff in the fist .. 1 square to them, upright), and how far round it is tipped (seconds, degrees: 180 upside down)
CARD = {'g_card': ([(0.12, -70), (0.34, 180), (0.62, 180), (0.92, 360)], [(0.05, 0), (0.18, 1)], []), 'g_card_near': ([], [(0, 1)], []),
        'g_card_over': ([(0.2, 0), (0.42, 180), (0.88, 180), (1.1, 360)], [(0, 1)], []), 'g_card_huh': ([], [(0, 1), (0.3, 0.7), (0.95, 0.7), (1.25, 1)], []),
        'g_card_shake': ([], [(0, 1), (0.22, 0.6), (1.5, 0.6)], [(0.02, 0), (0.2, 180), (1.3, 180), (1.5, 360)]), 'g_card_laugh': ([], [(0, 0.6), (0.2, 0.5), (1.4, 0.5), (1.8, 0.9)], []),
        'g_card_lower': ([], [(0, 0.9), (0.8, 0.9)], [])}
# in both his fists (seconds, how much): hung between them, tipped back to his eyes
BOTH = {'g_card': [(0.7, 0), (0.95, 1)], 'g_card_near': [(0, 1)], 'g_card_over': [(0, 1)], 'g_card_huh': [(0, 1), (0.25, 0), (1.05, 0), (1.3, 1)], 'g_card_shake': [(0, 1)],
        'g_card_laugh': [(0, 1), (0.2, 0), (1.2, 0), (1.45, 1)], 'g_card_lower': [(0.6, 1), (0.95, 0)]}
HANG = {'g_card_lower': [(0.7, 0), (1.45, 1)]}                             # let hang from a lowered fist (seconds, how much), its writing out
CARD_GRIP = (-10.5, 1.6, -1.0)   # in the right fist, by its edge
EYES = (0.0, 17.0, 14.0)           # where the sheet faces (geo px, his body): behind his eyes, so it stands half open to the room beside his face and not edge on
CARD_MID = np.array([-4.5, 2.5, 0]) / 16                                  # the sheet's middle from its origin (finale_props/venue card)
HOLD = np.array([2.6, 7.6, 1.8]) / 16                                     # the sheet's middle from his fist: out of the top of it on his side, and a little to the outside: clear of his face
OUT = os.path.join(os.path.dirname(__file__), '../src/main/java/com/groid/papon/finale/HeldAt.java')


def points(rig, clip):
    """The fist's end every STEP ticks, {in front, to his right, up} of his feet, in blocks (OfrendaBlocking.Pose.local)."""
    length = rig.channels(clip)[0]
    out = []
    for i in range(int(length * 20 / STEP) + 1):
        M, _ = rig.pose(clip, i * STEP / 20)
        p = (M[rig.index['fore_l']] @ np.array([*END, 1]))[:3] * SCALE / 16
        out.append((-p[2], -p[0], p[1] - GRIP))      # the rig faces -Z, his left is +X
    return out


def held_card(rig, clip, secs, M=None):
    """The card in his right fist, 4 x 4 in his own space (blocks; he faces -z, his right is +x): the sheet stands off the fist the way he
    holds a paper up to read, its writing back along the arm, at his eyes."""
    if M is None:
        M, _ = rig.pose(clip, secs)
    m = A.MIR @ M[rig.index['fore_r']] @ A.MIR        # the rig is written mirrored
    p = m[:3] @ np.array([-CARD_GRIP[0], CARD_GRIP[1], CARD_GRIP[2], 1])
    a = m[:3, :3] / np.linalg.norm(m[:3, :3], axis=0)
    face = np.stack([a[:, 0], -a[:, 2], a[:, 1]], 1)
    u, _, v = np.linalg.svd(face)
    face = u @ v
    keys, wrist, tip = CARD[clip]
    at = p * SCALE / 16
    k = float(np.interp(secs, *zip(*wrist)))
    if k > 0:
        b = A.MIR @ M[rig.index['body']] @ A.MIR
        eyes, up = (b[:3] @ np.array([*EYES, 1])) * SCALE / 16, b[:3, 1] / np.linalg.norm(b[:3, 1])
        z = eyes - (at + face @ HOLD)
        z /= np.linalg.norm(z)
        y = up - z * (up @ z)
        if np.linalg.norm(y) < 0.25:
            y = face[:, 1] - z * (face[:, 1] @ z)
        y /= np.linalg.norm(y)
        read = np.stack([np.cross(y, z), y, z], 1)
        q0, q1 = quat(face), quat(read)
        q = q0 * (1 - k) + (q1 if q0 @ q1 >= 0 else -q1) * k
        face = mat(q / np.linalg.norm(q))
    hold, h = HOLD, float(np.interp(secs, *zip(*HANG[clip]))) if clip in HANG else 0
    if h > 0:
        z = np.array([0.6, 0, -0.8])
        y = np.array([0.0, 1, 0])
        q0, q1 = quat(face), quat(np.stack([np.cross(y, z), y, z], 1))
        q = q0 * (1 - h) + (q1 if q0 @ q1 >= 0 else -q1) * h
        face = mat(q / np.linalg.norm(q))
        hold = HOLD * (1 - h) + np.array([-2.0, -4.5, 1.5]) / 16 * h
    turn = np.radians(np.interp(secs, *zip(*keys))) if keys else 0
    centre, two = at + face @ hold, float(np.interp(secs, *zip(*BOTH[clip]))) if clip in BOTH else 0
    if two > 0:
        n = A.MIR @ M[rig.index['fore_l']] @ A.MIR
        q = (n[:3] @ np.array([CARD_GRIP[0], CARD_GRIP[1], CARD_GRIP[2], 1])) * SCALE / 16
        b = A.MIR @ M[rig.index['body']] @ A.MIR
        up, back = b[:3, 1] / np.linalg.norm(b[:3, 1]), b[:3, 2] / np.linalg.norm(b[:3, 2])
        z = (b[:3] @ np.array([0, 19.5, -8, 1])) * SCALE / 16 - (at + q) / 2
        z = z / np.linalg.norm(z) + 0.8 * back
        z /= np.linalg.norm(z)
        y = up - z * (up @ z)
        y /= np.linalg.norm(y)
        flat = np.stack([np.cross(y, z), y, z], 1)
        q0, q1 = quat(face), quat(flat)
        g = q0 * (1 - two) + (q1 if q0 @ q1 >= 0 else -q1) * two
        face = mat(g / np.linalg.norm(g))
        centre = centre * (1 - two) + ((at + q) / 2 + flat[:, 1] * 0.17) * two
    # turned about the sheet's middle: it goes round between his fingers and ends in them by its other edge
    c, s = np.cos(turn), np.sin(turn)
    spin = np.array([[c, 0, s], [0, 1, 0], [-s, 0, c]])
    if tip:
        r = np.radians(np.interp(secs, *zip(*tip)))
        spin = np.array([[np.cos(r), -np.sin(r), 0], [np.sin(r), np.cos(r), 0], [0, 0, 1]]) @ spin
    out = np.eye(4)
    out[:3, :3] = face @ spin
    out[:3, 3] = centre - face @ (spin @ CARD_MID)
    return out


def quat(m):
    """(x, y, z, w)."""
    w = np.sqrt(max(0, 1 + m[0, 0] + m[1, 1] + m[2, 2])) / 2
    if w > 0.2:
        q = np.array([m[2, 1] - m[1, 2], m[0, 2] - m[2, 0], m[1, 0] - m[0, 1], 4 * w * w]) / (4 * w)
    else:
        i = int(np.argmax(np.diag(m)))
        j, k = (i + 1) % 3, (i + 2) % 3
        r = np.sqrt(max(0, 1 + m[i, i] - m[j, j] - m[k, k]))
        q = np.zeros(4)
        q[i], q[j], q[k], q[3] = r / 2, (m[j, i] + m[i, j]) / (2 * r), (m[k, i] + m[i, k]) / (2 * r), (m[k, j] - m[j, k]) / (2 * r)
    return q / np.linalg.norm(q)


def mat(q):
    x, y, z, w = q
    return np.array([[1 - 2 * (y * y + z * z), 2 * (x * y - z * w), 2 * (x * z + y * w)], [2 * (x * y + z * w), 1 - 2 * (x * x + z * z), 2 * (y * z - x * w)],
                     [2 * (x * z - y * w), 2 * (y * z + x * w), 1 - 2 * (x * x + y * y)]])


def cards(rig, clip):
    """Every tick {in front, right, up, qx, qy, qz, qw}: the turn from facing the way he does (a prop's +z) with yaw 0."""
    length, out, last = rig.channels(clip)[0], [], None
    back = np.diag([-1.0, 1, -1])                    # from his model's space (facing -z) to a prop's facing +z
    for i in range(int(round(length * 20)) + 1):
        m = held_card(rig, clip, min(length, i / 20))
        q = quat(back @ m[:3, :3])
        if last is not None and q @ last < 0:
            q = -q
        last = q
        p = m[:3, 3]
        out.append((-p[2], p[0], p[1], *q))
    return out


def entries(rows):
    return ',\n'.join('            Map.entry("%s", new float[]{%s})' % (c, ', '.join('%.*fF' % (2 if n == 3 or i % 7 < 3 else 3, v) for p in pts for i, v in enumerate(p))) for c, n, pts in rows)


def look(clips, out, n=8, size=(300, 260)):
    """The clips with the card in his hand, n moments of each, from three sides (no scene: light work)."""
    from PIL import Image, ImageDraw
    atlas = R.Atlas()
    rig = A.Rig('finale_ghost', 'finale_ghost', 'papon_finale', atlas)
    mesh = A.Mesh('card', atlas)
    atlas.bake()
    views = [((-0.3, 1.75, -4.6), (0, 0.9, 0), 40), ((3.6, 1.5, -1.8), (0, 1.0, -0.4), 40), ((2.0, 2.0, -4.2), (0.2, 1.1, 0), 40)]
    W, H = size
    sheet = Image.new('RGB', (W * n, H * len(views) * len(clips)))
    for c, clip in enumerate(clips):
        length = rig.channels(clip)[0]
        for i in range(n):
            t = length * i / (n - 1)
            M, vis = rig.pose(clip, t)
            P, UV, shade = rig.world(A.S(SCALE), M, vis)
            m = held_card(rig, clip, t, M)
            Q = mesh.P @ m[:3, :3].T + m[:3, 3]
            k = np.cross(Q[:, 1] - Q[:, 0], Q[:, 3] - Q[:, 0])
            k = -k / np.linalg.norm(k, axis=1)[:, None]
            for v, (eye, aim, fov) in enumerate(views):
                cv = A.Canvas(W, H, eye, aim, fov, 0, atlas)
                cv.color[:] = (0.16, 0.13, 0.14)
                cv.quads(P, UV, rig.tid, np.outer(0.45 + 0.55 * shade, np.ones(3)))
                cv.quads(Q, mesh.UV, mesh.tid[''], np.outer(0.75 + 0.2 * k[:, 1], np.ones(3)))
                im = Image.fromarray((np.clip(cv.color, 0, 1) * 255).astype(np.uint8))
                ImageDraw.Draw(im).text((4, 3), '%s %.2f' % (clip, t), fill=(255, 235, 150))
                sheet.paste(im, (W * i, H * (len(views) * c + v)))
    sheet.save(out)
    print(out)


def main():
    if '--look' in sys.argv:
        a = sys.argv[sys.argv.index('--look') + 1:]
        look(a[0].split(','), a[1] if len(a) > 1 else os.path.join(A.OUT, 'card.png'))
        return
    rig = A.Rig('finale_ghost', 'finale_ghost', 'papon_finale', R.Atlas())
    glass, sheet = entries([(c, 3, points(rig, c)) for c in CLIPS]), entries([(c, 7, cards(rig, c)) for c in CARD])
    with open(OUT, 'w', newline='\n') as f:
        f.write('''package com.groid.papon.finale;

import java.util.Map;

/** Generated by tools/finale_hand.py (never edit): the end of his left fist in each clip he holds his glass in, every STEP ticks, and the announcement in his right fist. */
final class HeldAt {
    private HeldAt() {}

    static final int STEP = %d;
    /** In front of him, to his right, up (OfrendaBlocking.Pose.local), three floats a sample. */
    static final Map<String, float[]> CLIPS = Map.ofEntries(
%s);
    /** The same, then which way it is turned (a quaternion on his own facing), seven floats a tick ({@link Card}). */
    static final Map<String, float[]> CARD = Map.ofEntries(
%s);

    /** {front, right, up} {@code ticks} into a clip, or null when he holds nothing in it. */
    static double[] at(String clip, float ticks) { return sample(CLIPS.get(clip), 3, ticks / STEP); }

    /** {front, right, up, qx, qy, qz, qw}, or null when the card is not in this clip. */
    static double[] card(String clip, float ticks) { return sample(CARD.get(clip), 7, ticks); }

    private static double[] sample(float[] k, int n, float at) {
        if (k == null) return null;
        float u = Math.max(0, Math.min(k.length / n - 1.001F, at));
        int i = (int) u;
        double f = u - i;
        double[] out = new double[n];
        for (int c = 0; c < n; c++) out[c] = k[i * n + c] * (1 - f) + k[i * n + n + c] * f;
        return out;
    }
}
''' % (STEP, glass, sheet))
    print(os.path.normpath(OUT))


if __name__ == '__main__':
    main()
