package com.groid.papon.boss;

import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * The Final Guardian's grand moves, worked out the same on the server (who gets hurt) and on every client (what is drawn:
 * client/MuertosArena): pure functions of a synced seed, the arena's size and the ticks into the move, so nothing more than
 * the move's start has to be sent.
 *
 *   La Pista de los Muertos   the floor as a dance floor of {@link #TILE}-block tiles; each measure a pattern of them flashes
 *                             in one colour on the band's beat, then erupts in spirit fire
 *   El Camino de Cempasúchil  a winding path of marigolds across the floor; the ectoplasm floods everything else, and the
 *                             path wilts from its start
 *   El Castillo               the fireworks tower: only its measurements (boss/Castillo)
 *
 * Offsets are from the arena's middle (x, z), the arena an ellipse of half-axes a, b.
 */
public final class Fiesta {
    private Fiesta() {}

    /** The fiesta's colours: marigold, rosa mexicano, turquoise, violet, lime, gold. */
    public static final int[] COLOURS = {0xFF9618, 0xEC2E8C, 0x28DCE6, 0x9646E6, 0x96F03C, 0xFFD63C};

    public static int colour(int i) { return COLOURS[Math.floorMod(i, COLOURS.length)]; }

    /** A beat of the band's last song (Persona Ideal, about 129 bpm), in ticks. */
    public static final double BEAT = 9.28;

    public static boolean onSand(double x, double z, double a, double b, double margin) {
        double ra = a - margin, rb = b - margin;
        return ra > 0 && rb > 0 && (x * x) / (ra * ra) + (z * z) / (rb * rb) <= 1;
    }

    // ------------------------------------------------------------------ La Pista de los Muertos

    public static final double TILE = 6;
    /** Ticks before its first beat (he lands in the middle and the floor lights up). */
    public static final int PISTA_LEAD = 26;
    public static final int PISTA_MEASURES = 14;

    /** The tick (into the move) of beat {@code k}. */
    public static int pistaBeat(double k) { return PISTA_LEAD + (int) Math.round(k * BEAT); }

    /** Measure m: its tiles flash from this beat ... */
    public static double warnBeat(int m) { return eruptBeat(m) - (m < 8 ? 2 : 1.5); }

    /** ... and go up on this one (every other beat, then faster). */
    public static double eruptBeat(int m) { return m < 8 ? 2 + m * 2 : 16 + (m - 7) * 1.5; }

    /** How long a tile's fire lasts (ticks). */
    public static final int ERUPT_TICKS = 6;

    /** The cell of a point (offsets from the middle). */
    public static int cell(double v) { return (int) Math.floor(v / TILE + 0.5); }

    /** Whether cell (i, j) is on the floor at all. */
    public static boolean tile(int i, int j, double a, double b) { return onSand(i * TILE, j * TILE, a, b, TILE * 0.55); }

    /**
     * Whether cell (i, j) goes up in measure m: a pattern per measure (checks, rings, stripes, diagonals, a lattice, big
     * checks). Never more than about half the floor, and a safe tile always within one tile of any other (the big checks
     * only while there are two beats of warning).
     */
    public static boolean pistaLit(int seed, int m, int i, int j) {
        Random r = new Random(seed * 31L + m * 7919L);
        int kind = r.nextInt(m < 4 ? 7 : 5);
        int p = r.nextInt(4);
        if (m == 0) kind = 0;
        return switch (kind) {
            case 0 -> ((i + j + p) & 1) == 0;
            case 1 -> (((int) Math.round(Math.sqrt(i * i + j * j)) + p) & 1) == 0;
            case 2 -> Math.floorMod(i + p, 2) == 0;
            case 3 -> Math.floorMod(j + p, 2) == 0;
            case 4 -> Math.floorMod(i + j + p, 4) < 2;
            case 5 -> Math.floorMod(Math.floorDiv(i + p, 2) + Math.floorDiv(j, 2), 2) == 0;
            default -> Math.floorMod(Math.abs(i), 3) == p % 3 || Math.floorMod(Math.abs(j), 3) == p % 3;
        };
    }

    public static int pistaColour(int seed, int m) { return colour(seed + m * 5); }

    // ------------------------------------------------------------------ El Camino de Cempasúchil

    /** Bloomed by; the dead rising from .. to; it starts to wilt; it is over. */
    public static final int CAMINO_BLOOM = 50, CAMINO_FLOOD = 44, CAMINO_FULL = 104, CAMINO_WILT = 130, CAMINO_DRAIN = 440;
    /** Half as wide as it is; how fast it wilts (blocks a tick: a little slower than you run); half of what a skull takes out of it. */
    public static final double CAMINO_WIDTH = 2.6, WILT_SPEED = 0.25, GAP = 1.6;

    /** {@code dice} (10 bits) and where it starts (offsets), in one number. */
    public static int caminoSeed(int dice, double x, double z, double a, double b) {
        double u = x / a, v = z / b;
        int ang = Math.floorMod((int) Math.round(Math.atan2(v, u) / (Math.PI * 2) * 256), 256), r = (int) Math.round(Math.min(0.9, Math.hypot(u, v)) * 63);
        return dice & 1023 | ang << 10 | r << 18;
    }

    /** The road: points (x, z offsets) a block apart, from where you were to the far side, winding. Cached by key. */
    public static double[][] camino(int seed, double a, double b) {
        long key = seed * 1000003L + Math.round(a * 10) * 1009L + Math.round(b * 10);
        Cached got = cached;
        if (got != null && got.key == key) return got.pts;
        Random r = new Random(seed * 7919L);
        double ang = (seed >> 10 & 255) / 256.0 * Math.PI * 2, f = (seed >> 18 & 63) / 63.0;
        double sx = Math.cos(ang) * f * a, sz = Math.sin(ang) * f * b, ex = -Math.cos(ang) * 0.82 * a, ez = -Math.sin(ang) * 0.82 * b;
        if (Math.hypot(ex - sx, ez - sz) < 48) {
            ex = (sx > 0 ? -0.84 : 0.84) * a;
            ez = 0.15 * b * (r.nextBoolean() ? 1 : -1);
        }
        int n = 6;
        double dir = r.nextBoolean() ? 1 : -1, far = Math.hypot(ex - sx, ez - sz), px = -(ez - sz) / far, pz = (ex - sx) / far;
        List<double[]> ctrl = new ArrayList<>();
        for (int k = 0; k < n; k++) {
            double u = k / (n - 1.0), w = k == 0 || k == n - 1 ? 0 : (k % 2 == 0 ? 1 : -1) * dir * (5.5 + 3.5 * r.nextDouble());
            double x = sx + (ex - sx) * u + px * w, z = sz + (ez - sz) * u + pz * w, over = Math.hypot(x / (a - 5), z / (b - 5));
            ctrl.add(over > 1 && k > 0 ? new double[]{x / over, z / over} : new double[]{x, z});
        }
        List<double[]> pts = new ArrayList<>();
        for (int k = 0; k < n - 1; k++) {
            double[] p0 = ctrl.get(Math.max(0, k - 1)), p1 = ctrl.get(k), p2 = ctrl.get(k + 1), p3 = ctrl.get(Math.min(n - 1, k + 2));
            for (int s = 0; s < 40; s++) {
                double t = s / 40.0, t2 = t * t, t3 = t2 * t;
                double x = 0.5 * (2 * p1[0] + (-p0[0] + p2[0]) * t + (2 * p0[0] - 5 * p1[0] + 4 * p2[0] - p3[0]) * t2 + (-p0[0] + 3 * p1[0] - 3 * p2[0] + p3[0]) * t3);
                double z = 0.5 * (2 * p1[1] + (-p0[1] + p2[1]) * t + (2 * p0[1] - 5 * p1[1] + 4 * p2[1] - p3[1]) * t2 + (-p0[1] + 3 * p1[1] - 3 * p2[1] + p3[1]) * t3);
                pts.add(new double[]{x, z});
            }
        }
        pts.add(ctrl.get(n - 1));
        // resampled a block apart
        List<double[]> out = new ArrayList<>();
        out.add(pts.get(0));
        double carry = 0;
        for (int i = 1; i < pts.size(); i++) {
            double[] p = pts.get(i - 1), q = pts.get(i);
            double d = Math.hypot(q[0] - p[0], q[1] - p[1]);
            double s = 1 - carry;
            while (s <= d) {
                double k = s / d;
                out.add(new double[]{p[0] + (q[0] - p[0]) * k, p[1] + (q[1] - p[1]) * k});
                s += 1;
            }
            carry = d - (s - 1);
        }
        double[][] pts2 = out.toArray(new double[0][]);
        cached = new Cached(key, pts2);
        return pts2;
    }

    /** The last path worked out (the server and the client thread both ask: one object, swapped whole). */
    private record Cached(long key, double[][] pts) {}

    private static volatile Cached cached;

    /** How much of the path has bloomed (blocks from its start), t ticks into the move. */
    public static double bloomed(double t, int len) { return len >= 10000 ? t >= CAMINO_BLOOM ? 1e9 : t * 1.6 : Math.min(len, t / CAMINO_BLOOM * len); }

    /** Where the wilting has reached (blocks from its start). */
    public static double wilted(double t) { return Math.max(0, (t - CAMINO_WILT) * WILT_SPEED); }

    /** How high the flood is, 0..1. */
    public static float flood(double t) {
        if (t < CAMINO_FLOOD) return 0;
        if (t < CAMINO_FULL) return (float) ((t - CAMINO_FLOOD) / (CAMINO_FULL - CAMINO_FLOOD));
        if (t < CAMINO_DRAIN) return 1;
        return (float) Math.max(0, 1 - (t - CAMINO_DRAIN) / 16.0);
    }

    /** The pieces he blows out of it: the middle of each, as so many blocks along. */
    public static int[] caminoGaps(int seed, int len) {
        Random r = new Random(seed * 31L + 5);
        List<Integer> l = new ArrayList<>();
        for (int i = 17 + r.nextInt(4); i < len - 9; i += 10 + r.nextInt(5)) l.add(i);
        return l.stream().mapToInt(Integer::intValue).toArray();
    }

    /** When: a second and a half before you would be there. */
    public static int gapAt(int i) { return 80 + (int) (i * 3.57); }

    public static int nearest(double[][] path, double x, double z) {
        int at = 0;
        double best = 1e9;
        for (int i = 0; i < path.length; i++) {
            double d = (path[i][0] - x) * (path[i][0] - x) + (path[i][1] - z) * (path[i][1] - z);
            if (d < best) {
                best = d;
                at = i;
            }
        }
        return at;
    }

    /** Whether that much of it along is still there. */
    public static boolean blooms(int[] gaps, double i, double t) {
        if (i < wilted(t) || i > bloomed(t, 10000)) return false;
        for (int g : gaps) if (t >= gapAt(g) && Math.abs(i - g) < GAP) return false;
        return true;
    }

    /** Whether a point (offsets) is on what is left of it. */
    public static boolean onCamino(double[][] path, int[] gaps, double x, double z, double t) {
        int i = nearest(path, x, z);
        return Math.hypot(path[i][0] - x, path[i][1] - z) <= CAMINO_WIDTH + 0.2 && blooms(gaps, i, t);
    }

    // ------------------------------------------------------------------ El Castillo

    /** The tower (boss/Castillo, client/PropRenderer): up by RISE, its fuse lit at FUSE, its wheels one after another from TIER_START. */
    public static final int CASTILLO_TIERS = 4, TIER_EVERY = 5, TIER_START = 44, RISE = 26, FUSE = 32;
    /** Half its width, its wheels' reach, its height to the crown. */
    public static final double TOWER_HALF = 2.8, WHEEL_R = 4.6, TOWER_TOP = 26;

    public static int tierStart(int tier) { return TIER_START + tier * TIER_EVERY; }

    public static int arms(int tier) { return 5 + tier; }

    /** Each tier's wheel: its height on the tower (blocks over the floor). */
    public static double tierHeight(int tier) { return 4.5 + tier * 5.2; }
}
