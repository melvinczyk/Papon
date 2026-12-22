package com.groid.papon.finale;

import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

import static com.groid.papon.finale.Ofrenda.*;

/**
 * Opposing Force's Skyvern in the air, as its mod flies it (2026-12-22, the user: "it doesnt look like the way it does when it flies in game"): a head, and {@link #LINKS} pieces that are
 * each somebody of their own, every one of them making for its place behind whoever is ahead, eight tenths of the way there a tick: three parts along the line between
 * the two, one part straight behind the way that one points (all of it that way, as in the mod, throws the tail outwards in our turns, through the walls). So a turn runs down it like a
 * rope, and a dive goes through it as a wave. Worked out once, a tick at a time, from where the head goes; read back by time. Pure.
 */
public final class Sky {
    private Sky() {}

    /** Its body and its tail; how big it is drawn; the middle of a piece over its feet, and how far apart they keep, in its own blocks. */
    public static final int LINKS = 14;
    static final float K = 1.19F;
    private static final double MID = 0.41, GAP = 0.85, NECK = 0.3;

    /** The four of the pieces: arms, arms the other way round, the tail; else plain. */
    static String part(int i) { return i == LINKS - 1 ? "tail" : i % 8 == 5 && i < 11 ? "arms2" : i % 4 == 1 && i < 11 ? "arms" : "body"; }

    /** Somewhere, and which way it points: at its feet, as a {@link Rope.Act} has it. */
    record At(Vec3 at, float yaw, float pitch) {}

    private interface Way { Vec3 at(float t); }

    /** One stretch of it, cut to cut: where the head's middle is. */
    private record Leg(int from, int to, Way way, float[][] at) {}

    /** Round the hall: down the aisles between the lamps, over the floor before the stage, back along the doors; crossing itself in the middle. */
    private static final double[][] LAP = {{13, 578}, {13, 587}, {17, 592.4}, {23, 593}, {28.4, 590.4}, {29.2, 585}, {27, 579.6}, {21, 578}, {13, 578}, {4, 578}, {-1.4, 579.8}, {-3, 585}, {-1.4, 591}, {3, 593.4}, {9, 592.6}, {13, 587}, {13, 578}, {15, 571.5}, {22, 569.8}, {31.4, 569.7}, {36.2, 574}, {31.4, 578.1}, {22, 578}, {13, 578}, {4, 578}, {-1.2, 577.4}, {-3, 574}, {-1.2, 570.6}, {4, 569.8}, {11, 571.5}};
    private static final double SPEED = 0.256;
    private static final double[] ALONG = new double[LAP.length * 40 + 1];

    private static double spline(double a, double b, double c, double d, double u) { return 0.5 * (2 * b + (c - a) * u + (2 * a - 5 * b + 4 * c - d) * u * u + (3 * b - a - 3 * c + d) * u * u * u); }

    private static Vec3 lap(double u) {
        int n = LAP.length, i = Math.floorMod((int) Math.floor(u), n);
        double k = u - Math.floor(u);
        double[] a = LAP[(i + n - 1) % n], b = LAP[i], c = LAP[(i + 1) % n], d = LAP[(i + 2) % n];
        return new Vec3(spline(a[0], b[0], c[0], d[0], k), 0, spline(a[1], b[1], c[1], d[1], k));
    }

    static {
        for (int i = 1; i < ALONG.length; i++) ALONG[i] = ALONG[i - 1] + lap((i - 1) / 40.0).distanceTo(lap(i / 40.0));
    }

    private static Vec3 round(float t) {
        double all = ALONG[ALONG.length - 1], s = ((t * SPEED) % all + all) % all;
        int i = java.util.Arrays.binarySearch(ALONG, s);
        i = Mth.clamp(i < 0 ? -i - 2 : i, 0, ALONG.length - 2);
        Vec3 p = lap((i + (s - ALONG[i]) / Math.max(1e-6, ALONG[i + 1] - ALONG[i])) / 40);
        // up under the roof, and down over their heads again; its whole length in it
        return p.add(0, Room.Y + 8.0 + 1.9 * Math.sin(t * 0.031) + 0.6 * Math.sin(t * 0.083 + 1), 0);
    }

    /** Low over the floor with three on its back (SKYV). */
    private static Vec3 ridden(float t) { double u = (t - Room.cut(SKYV)) / (BIGS - SKYV); return new Vec3(5.2 + 16.8 * u, Room.Y + 4.1 + 0.45 * Math.sin(t * 0.12), 583.5 + 1.5 * Math.sin(u * 3)); }

    private static Leg[] legs;

    private static synchronized Leg[] legs() {
        if (legs != null) return legs;
        float[] at = {SHUT, Room.cut(SKYV), Room.cut(BIGS), Room.cut(RIDE4), Room.cut(CHORUS3), LENS + 2};
        Way[] way = {Sky::round, Sky::ridden, Sky::round, Room::lastInLine, Sky::round};
        Leg[] l = new Leg[way.length];
        for (int i = 0; i < l.length; i++) l[i] = fly((int) at[i], (int) Math.ceil(at[i + 1]) + 1, way[i], i == 3);
        return legs = l;
    }

    /** {@code line}: last in the conga, along the floor, the steps going down it from its head to its tail (its way is straight: a slow one that sways would swing the whole of it round). */
    private static Leg fly(int from, int to, Way way, boolean line) {
        int lead = 60;
        float[][] out = new float[to - from + 1][(LINKS + 1) * 5];
        Vec3[] p = new Vec3[LINKS + 1];
        for (int i = 0; i <= LINKS; i++) p[i] = way.at(from - lead).add(way.at(from - lead).subtract(way.at(from - lead + 1)).normalize().scale((i * GAP + (i > 0 ? NECK : 0)) * K));
        Vec3[] face = new Vec3[LINKS + 1];
        for (int t = from - lead; t <= to; t++) {
            Vec3 v = way.at(t + 1).subtract(way.at(t - 1)).scale(0.5);
            double speed = Math.min(1, v.length());
            p[0] = way.at(t);
            Vec3 on = v.lengthSqr() < 1e-8 ? new Vec3(1, 0, 0) : v.normalize();
            face[0] = face[0] == null ? on : face[0].lerp(on, 0.35).normalize();
            for (int i = 1; i <= LINKS; i++) {
                Vec3 on1 = face[i - 1].lerp(p[i - 1].subtract(p[i]).normalize(), 0.76).normalize();
                Vec3 want = p[i - 1].subtract(on1.scale((GAP + (i == 1 ? NECK : 0)) * (1 - 0.3 * speed) * K));
                p[i] = p[i].lerp(want, 0.8);
                face[i] = p[i - 1].subtract(p[i]).normalize();
            }
            if (t < from) continue;
            if (line) {
                Vec3[] w = new Vec3[LINKS + 1];
                for (int i = 0; i <= LINKS; i++) { double s = (t - RIDE4 - i * 3.2) / 26 * Math.PI; w[i] = queue(p[0], (i * GAP + (i > 0 ? NECK : 0)) * K).add(0, 0.3 * Math.sin(s) * Math.sin(s), 0.3 * Math.sin(2 * s)); }
                for (int i = 0; i <= LINKS; i++) put(out[t - from], i, w[i], (i == 0 ? w[0].subtract(w[1]) : w[i - 1].subtract(w[i])).normalize());
                continue;
            }
            for (int i = 0; i <= LINKS; i++) put(out[t - from], i, p[i], face[i]);
        }
        return new Leg(from, to, way, out);
    }

    /** So far behind its head in the line: straight back, and round the corner before the east wall. */
    private static Vec3 queue(Vec3 head, double back) {
        double r = 2.2, straight = Math.max(0, 38 - r - head.x), u = back - straight;
        if (u <= 0) return head.add(back, 0, 0);
        double a = Math.min(u / r, Math.PI / 2);
        return head.add(straight + r * Math.sin(a), 0, -r * (1 - Math.cos(a)) - Math.max(0, u - r * Math.PI / 2));
    }

    private static void put(float[] o, int i, Vec3 p, Vec3 face) {
        double flat = Math.sqrt(face.x * face.x + face.z * face.z), tilt = -Math.atan2(face.y, flat);
        // its feet from its middle, pitched as it is
        Vec3 up = new Vec3(face.x / Math.max(1e-6, flat) * Math.sin(tilt), Math.cos(tilt), face.z / Math.max(1e-6, flat) * Math.sin(tilt)).scale(MID * K);
        o[i * 5] = (float) (p.x - up.x); o[i * 5 + 1] = (float) (p.y - up.y); o[i * 5 + 2] = (float) (p.z - up.z);
        o[i * 5 + 3] = (float) Math.toDegrees(Math.atan2(-face.x, face.z)); o[i * 5 + 4] = (float) Math.toDegrees(tilt);
    }

    /** In the picture: over the back rows, its head by the middle, the rest of it away behind them. */
    private static final double[][] CURL = {{14.4, 6.7, 606.4}, {12.6, 7.4, 607.9}, {10.2, 8.9, 608.9}, {7.2, 10.2, 609.2}, {4.0, 10.4, 608.8}, {1.0, 9.6, 608.2}, {-1.6, 8.4, 607.8}, {-4, 7.4, 607.6}};
    private static float[] curl;

    private static synchronized float[] curl() {
        if (curl != null) return curl;
        float[] o = new float[(LINKS + 1) * 5];
        Vec3 was = null;
        double u = 0;
        for (int i = 0; i <= LINKS; i++) {
            double go = i == 0 ? 0 : (GAP + (i == 1 ? NECK : 0)) * K;
            Vec3 p = hung(u);
            for (double left = go; left > 0 && u < CURL.length - 1.01; left -= 0.02) { double du = 0.02 / Math.max(0.1, hung(u).distanceTo(hung(u + 0.01)) * 100); u += du; p = hung(u); }
            put(o, i, p, was == null ? new Vec3(0.743, -0.12, -0.669).normalize() : was.subtract(p).normalize());
            was = p;
        }
        return curl = o;
    }

    private static Vec3 hung(double u) {
        int n = CURL.length, i = Mth.clamp((int) u, 0, n - 2);
        double k = u - i;
        double[] a = CURL[Math.max(0, i - 1)], b = CURL[i], c = CURL[i + 1], d = CURL[Math.min(n - 1, i + 2)];
        return new Vec3(spline(a[0], b[0], c[0], d[0], k), Room.Y + 2 + spline(a[1], b[1], c[1], d[1], k), spline(a[2], b[2], c[2], d[2], k));
    }

    /** 0 its head; 1 to {@link #LINKS} the rest. */
    static At at(float t, int i) {
        if (t >= LENS) { float[] c = curl(); return new At(new Vec3(c[i * 5], c[i * 5 + 1], c[i * 5 + 2]), c[i * 5 + 3], c[i * 5 + 4]); }
        Leg l = legs()[0];
        for (Leg q : legs()) if (t >= q.from) l = q;
        float s = Mth.clamp(t - l.from, 0, l.at.length - 1.001F);
        int n = (int) s;
        float k = s - n;
        float[] a = l.at[n], b = l.at[n + 1];
        int o = i * 5;
        return new At(new Vec3(Mth.lerp(k, a[o], b[o]), Mth.lerp(k, a[o + 1], b[o + 1]), Mth.lerp(k, a[o + 2], b[o + 2])), Mth.rotLerp(k, a[o + 3], b[o + 3]), Mth.lerp(k, a[o + 4], b[o + 4]));
    }
}
