package com.groid.papon.finale;

import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/**
 * The show's light at one moment, taken once and asked at many places (client/FinaleLight lights the hall's blocks and everyone in it by it): the same as {@link Show#light} and
 * {@link Show#glow}, without working out the song again for every corner of the hall. tools/finale_raster.py: {@code lights}. Also the ordinary light the simulator's picture has.
 */
public final class Lamps {
    private static final float[] BAR = {1F, 0.96F, 0.88F};
    private final boolean inside, plain, dark;
    private final float house, bar, stage;
    private final float[] wash, night = {0.03F, 0.045F, 0.09F};
    private final double[][] keys, wisps;

    private Lamps(float t) {
        boolean slash = t > SLASH_A && t < SLASH_B;
        float stroke = slash ? Show.stroke(t) : 1;
        inside = t >= Ofrenda.WISPS && t < Ofrenda.END;
        plain = slash || t < Ofrenda.DIM || t >= Ofrenda.END;
        dark = Show.dark(t);
        house = plain ? stroke : Show.house(t);
        bar = plain ? stroke : Show.bar(t);
        stage = plain ? stroke : Show.stage(t);
        wash = plain ? new float[]{1, 1, 1} : Show.wash(t);
        List<double[]> k = new ArrayList<>(), w = new ArrayList<>();
        for (Show.Key q : Show.hung()) if (t >= q.from() && t < q.to()) k.add(new double[]{q.x(), q.y(), q.z(), 1 / (q.r() * q.r()), q.rgb()[0] * stroke, q.rgb()[1] * stroke, q.rgb()[2] * stroke, q.r()});
        if (inside) for (Wisps.W q : Wisps.W.values()) {
            float a = Wisps.light(q, t);
            if (a <= 0) continue;
            Vec3 at = Wisps.at(q, t);
            boolean dim = t >= Ofrenda.DIM && t < Ofrenda.SONG;
            double r = dark ? 13 : dim ? 6.5 : 3.2;
            a *= dark ? 0.72F : dim ? 0.6F : 0.22F;
            w.add(new double[]{at.x, at.y, at.z, 1 / (r * r), a * q.rgb[0], a * q.rgb[1], a * q.rgb[2], r});
        }
        keys = k.toArray(new double[0][]);
        wisps = w.toArray(new double[0][]);
    }

    private static final float SLASH_A = Ofrenda.SLASH4 - 11, SLASH_B = Ofrenda.SLASH4 + 24;

    public static Lamps at(float t) { return new Lamps(t); }

    /** {@code out[0..2]} multiplies the ordinary light at a place, {@code out[3..5]} is added to it. */
    public void light(double x, double y, double z, float[] out) {
        out[0] = out[1] = out[2] = 1;
        out[3] = out[4] = out[5] = 0;
        for (double[] k : keys) ball(k, x, y, z, 1, out);
        if (z < FinaleSet.VENUE_Z0 || !inside) return;
        for (double[] k : wisps) ball(k, x, y, z, 0.55, out);
        boolean on = z >= 599.6, atBar = z < 574.6 && x > 16;
        float wide = (float) Mth.clamp((z - 588) / 11, 0, 1) * 0.35F * stage, near = (on ? 1 : (float) Mth.clamp((z - 580) / 19, 0, 1) * 0.75F + 0.12F) * 0.24F * stage;
        for (int i = 0; i < 3; i++) {
            out[i] = plain ? house : on ? stage * wash[i] : atBar ? bar * BAR[i] : house + wide * wash[i];
            if (!plain) out[3 + i] += dark ? night[i] : near * wash[i];
        }
    }

    /** What there is of this light in a box {@code size} a side: the same number, the same light on everything in it. */
    public int on(double x, double y, double z, double size) {
        int h = java.util.Objects.hash(inside, plain, dark, house, bar, stage, java.util.Arrays.hashCode(wash));
        double cx = x + size / 2, cy = y + size / 2, cz = z + size / 2, far = size * 0.87;
        for (double[][] of : new double[][][]{keys, wisps}) for (double[] k : of) {
            double dx = cx - k[0], dy = (cy - k[1]) * 0.74, dz = cz - k[2], d = k[7] + far;
            if (dx * dx + dy * dy + dz * dz < d * d) h = h * 31 + java.util.Arrays.hashCode(k);
        }
        return h;
    }

    /** The most lamps that light one part of the hall at once. */
    public static final int MOST = 16;

    /** For the card (shaders/core/finale_hall.vsh does {@link #light} there): the lamps that reach a box {@code size} a side, four numbers each: where and 1 over the reach squared; colour and how tall. */
    public int near(double x, double y, double z, double size, float[] at, float[] hue) {
        double cx = x + size / 2, cy = y + size / 2, cz = z + size / 2, far = size * 0.87;
        int n = 0;
        for (double[][] of : new double[][][]{keys, wisps}) {
            double tall = of == keys ? 1 : 0.55;
            for (double[] k : of) {
                double dx = cx - k[0], dy = (cy - k[1]) * 0.74, dz = cz - k[2], d = k[7] + far;
                if (n == MOST || dx * dx + dy * dy + dz * dz >= d * d) continue;
                for (int i = 0; i < 4; i++) at[n * 4 + i] = (float) k[i];
                for (int i = 0; i < 3; i++) hue[n * 4 + i] = (float) k[4 + i];
                hue[n++ * 4 + 3] = (float) tall;
            }
        }
        return n;
    }

    /** The house's, the bar's and the stage's light, and how it goes: 0 nobody in yet, 1 plain, 2 the show, 3 the blackout. */
    public float[] house() { return new float[]{house, bar, stage, !inside ? 0 : plain ? 1 : dark ? 3 : 2}; }

    public float[] wash() { return wash; }

    /** Which of the hall's lights a place is under: 0 out on the street, 1 on the stage, 2 at the bar, 3 in the hall. */
    public static int part(double x, double z) { return z < FinaleSet.VENUE_Z0 ? 0 : z >= 599.6 ? 1 : z < 574.6 && x > 16 ? 2 : 3; }

    private static void ball(double[] k, double x, double y, double z, double tall, float[] out) {
        double dx = x - k[0], dy = y - k[1], dz = z - k[2], d = (dx * dx + tall * dy * dy + dz * dz) * k[3];
        if (d >= 1) return;
        float a = (float) ((1 - d) * (1 - d));
        for (int i = 0; i < 3; i++) out[3 + i] += a * (float) k[4 + i];
    }

    // ------------------------------------------------------------------ the ordinary light

    private static final float[] NIGHT = {0.20F, 0.23F, 0.34F}, WARM = {1.0F, 0.80F, 0.56F};
    private static final java.util.Set<String> LIT = java.util.Set.of("lantern", "campfire", "glowstone", "ochre_froglight", "sea_lantern", "shroomlight");
    @javax.annotation.Nullable private static int[][] sources;

    /** The night and a lamp's warmth at a block light level, 0..1 each, whatever the player's own brightness is set to (tools/finale_animatic.py: light_rgb). */
    public static void ordinary(float level, float[] out) {
        float f = Mth.clamp(level, 0, 15) / 15, b = f / (4 - 3 * f), n = 1 - b, c = 0.5F * b + 0.5F * (1 - n * n * n * n);
        for (int i = 0; i < 3; i++) out[i] = Math.min(1, NIGHT[i] + WARM[i] * c);
    }

    /** Whether a block shines of itself. */
    public static boolean shines(String path) { return LIT.contains(path); }

    /** The block light the venue's own lamps give a place, between levels too. */
    public static float level(double x, double y, double z) {
        if (sources == null) {
            List<int[]> l = new ArrayList<>();
            for (FinaleSet.Piece p : FinaleSet.roadPieces()) {
                String id = p.block();
                int c = id.indexOf(':'), b = id.indexOf('[');
                if (p.z1() < FinaleSet.VENUE_Z0 - 70 || !shines(id.substring(c + 1, b < 0 ? id.length() : b))) continue;
                for (int i = p.x0(); i <= p.x1(); i++) for (int j = p.y0(); j <= p.y1(); j++) for (int k = p.z0(); k <= p.z1(); k++) l.add(new int[]{i, j, k});
            }
            sources = l.toArray(new int[0][]);
        }
        double most = 0;
        for (int[] s : sources) {
            double d = 15 - Math.abs(x - s[0] - 0.5) - Math.abs(z - s[2] - 0.5);
            if (d > most) most = Math.max(most, d - Math.abs(y - s[1] - 0.5));
        }
        return (float) most;
    }
}
